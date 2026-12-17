package com.brandanalytics.processing;

import com.brandanalytics.processing.repository.MentionRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.file.Files;
import java.security.*;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.junit.jupiter.api.AfterAll;
import java.util.*;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=${TEST_POSTGRES_URL}",
        "spring.datasource.username=${TEST_POSTGRES_USER}",
        "spring.datasource.password=${TEST_POSTGRES_PASSWORD}",
        "ml.service.url=http://127.0.0.1:55335",
        "logging.level.root=WARN"
})
@EmbeddedKafka(partitions = 3, topics = "raw-mentions", brokerProperties = "auto.create.topics.enable=false")
class ProcessingIT {
    @Autowired KafkaTemplate<Object, Object> kafka;
    @Autowired MentionRepository repo;
    @Autowired EmbeddedKafkaBroker broker;

    @Test void duplicateAndMissingText() throws Exception {
        UUID brand = UUID.randomUUID(), event = UUID.randomUUID();
        byte[] msg = """
                {"brandId":"%s","eventId":"%s","sourceId":"rss","url":"https://lenta.ru/news",
                "title":"хороший","text":null,"collectedAt":"2026-12-17T20:12:19Z"}
                """.formatted(brand, event).getBytes(StandardCharsets.UTF_8);
        kafka.send("raw-mentions", brand.toString(), msg).get();
        kafka.send("raw-mentions", brand.toString(), msg).get();
        for (int i = 0; i < 100 && !repo.existsByEventId(event); i++) Thread.sleep(150);
        assertTrue(repo.existsByEventId(event));
        var end = Instant.parse("2027-01-01T00:00:00Z");
        var rows = repo.analytics(brand, Instant.EPOCH, end);
        assertEquals(1, rows.size());
        assertEquals("POSITIVE", rows.getFirst().getSentiment().name());
        assertTrue(repo.analytics(UUID.randomUUID(), Instant.EPOCH, end).isEmpty());
        assertEquals(1, repo.findByBrandIdAndCollectedAtGreaterThanEqualAndCollectedAtLessThan(
                brand, Instant.EPOCH, end).size());
    }

    @Test void invalidEventReachesDlt() throws Exception {
        String key = UUID.randomUUID().toString();
        try (var consumer = new KafkaConsumer<>(Map.of(
                "bootstrap.servers", broker.getBrokersAsString(),
                "group.id", "observer-" + key, "auto.offset.reset", "earliest"),
                new StringDeserializer(), new ByteArrayDeserializer())) {
            consumer.subscribe(List.of("raw-mentions-dlt"));
            byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
            kafka.send("raw-mentions", key, body).get();
            long until = System.nanoTime() + Duration.ofSeconds(35).toNanos();
            while (System.nanoTime() < until) {
                for (var record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) {
                        assertArrayEquals(body, record.value());
                        return;
                    }
                }
            }
            fail("Invalid event did not reach DLT");
        }
    }

    private static HttpServer collection;
    private static KeyPair keys;
    private static final UUID owner = UUID.randomUUID();
    private static final UUID other = UUID.randomUUID();
    private static String ownerJwt;
    private static String otherJwt;
    @Value("${local.server.port}") int port;

    @DynamicPropertySource
    static void mockCollection(DynamicPropertyRegistry registry) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keys = generator.generateKeyPair();
        var pem = Files.createTempFile("test-public-", ".pem");
        pem.toFile().deleteOnExit();
        Files.writeString(pem, "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getEncoder().encodeToString(keys.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n");
        registry.add("app.jwt.public-key-path", () -> pem.toUri().toString());
        ownerJwt = token(owner, "access");
        otherJwt = token(other, "access");
        collection = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        collection.createContext("/brands/me", exchange -> {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            UUID id = ("Bearer " + ownerJwt).equals(auth) ? owner : other;
            byte[] body = ("{\"brandId\":\"" + id + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type","application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        collection.start();
        registry.add("app.collection-url", () -> "http://127.0.0.1:" + collection.getAddress().getPort());
    }

    @AfterAll static void stopServer() {
        if (collection != null) collection.stop(0);
    }

    private static String token(UUID id, String type) throws Exception {
        var enc = Base64.getUrlEncoder().withoutPadding();
        String claims = "{\"sub\":\"" + id + "\",\"tokenType\":\"" + type
                + "\",\"exp\":" + Instant.now().plusSeconds(120).getEpochSecond() + "}";
        String payload = enc.encodeToString("{\"alg\":\"RS256\"}".getBytes(StandardCharsets.UTF_8))
                + "." + enc.encodeToString(claims.getBytes(StandardCharsets.UTF_8));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keys.getPrivate());
        signature.update(payload.getBytes(StandardCharsets.US_ASCII));
        return payload + "." + enc.encodeToString(signature.sign());
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return HttpClient.newHttpClient().send(req.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void accessAndIsolation() throws Exception {
        var mention = new com.brandanalytics.processing.entity.Mention();
        mention.setBrandId(owner);
        mention.setSourceId("rss");
        mention.setUrl("https://example.com/" + owner);
        mention.setCollectedAt(Instant.now().minusSeconds(1));
        var id = repo.saveAndFlush(mention).getId();
        assertEquals(401, get("/mentions", null).statusCode());
        assertEquals(401, get("/mentions", token(owner, "refresh")).statusCode());
        assertEquals(200, get("/mentions/" + id, ownerJwt).statusCode());
        assertEquals(404, get("/mentions/" + id, otherJwt).statusCode());
        assertTrue(get("/mentions", ownerJwt).body().contains(id.toString()));
        var otherList = get("/mentions?brandId=" + owner, otherJwt);
        assertEquals(200, otherList.statusCode());
        assertFalse(otherList.body().contains(id.toString()));
        assertTrue(get("/analytics/overview", ownerJwt).body().contains("\"totalMentions\":1"));
        assertTrue(get("/analytics/overview", otherJwt).body().contains("\"totalMentions\":0"));
        assertEquals(200, get("/analytics/timeseries", ownerJwt).statusCode());
    }
}
