package com.brandanalytics.processing;

import com.brandanalytics.processing.controller.*;
import com.brandanalytics.processing.dto.*;
import com.brandanalytics.processing.entity.*;
import com.brandanalytics.processing.repository.MentionRepository;
import com.brandanalytics.processing.repository.MentionRepository.AnalyticsRow;
import com.brandanalytics.processing.service.*;
import com.brandanalytics.processing.kafka.RawMentionConsumer;
import com.sun.net.httpserver.HttpServer;
import jakarta.validation.Validator;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BackendTest {
    private final UUID brand = UUID.randomUUID();
    private final UUID job = UUID.randomUUID();
    private final Instant date = Instant.parse("2026-12-17T20:12:19Z");
    private final MentionRepository repo = mock(MentionRepository.class);
    private final SentimentAnalyzer ml = mock(SentimentAnalyzer.class);
    private final MentionProcessingService processor =
            new MentionProcessingService(repo, new NormalizationService(), new TextCleaner(), ml);
    private final BrandResolver resolver = mock(BrandResolver.class);
    private final Jwt jwt = mock(Jwt.class);

    private RawMention rss() {
        return new RawMention(UUID.randomUUID(), brand, "rss", "123", job,
                "https://lenta.ru/test", "Новости России", null, null, null, date);
    }

    @Test void titleOnlyAndJobId() {
        when(ml.analyze("Новости России")).thenReturn(new SentimentResult(Sentiment.NEUTRAL, .8f, "test"));
        assertTrue(processor.process(rss()));
        verify(repo).save(argThat(m -> job.equals(m.getJobId()) && m.getText() == null
                && brand.equals(m.getBrandId()) && m.getEventId() != null));
    }

    @Test void emptyContentRejected() {
        var raw = rss();
        raw.setTitle("   ");
        assertThrows(IllegalArgumentException.class, () -> processor.process(raw));
        verifyNoInteractions(ml);
    }

    @Test void repeatedDelivery() {
        var raw = rss();
        when(repo.existsByEventId(raw.getEventId())).thenReturn(true);
        assertFalse(processor.process(raw));
        verifyNoInteractions(ml);
    }

    @Test void samePublicationAnotherJob() {
        when(repo.existsByBrandIdAndSourceIdAndExternalId(brand,"rss","123")).thenReturn(true);
        assertFalse(processor.process(rss()));
        verifyNoInteractions(ml);
    }

    @Test void queryIsPartOfUrl() {
        assertEquals("https://a.ru/news?id=10",
                new NormalizationService().normalizeUrl("https://A.ru/news?id=10#top"));
    }

    @Test void analyticsAndGaps() {
        var row = mock(AnalyticsRow.class);
        when(row.getCollectedAt()).thenReturn(date);
        when(row.getSentiment()).thenReturn(Sentiment.POSITIVE);
        when(row.getSourceId()).thenReturn("rss");
        when(row.getUrl()).thenReturn("https://lenta.ru/news");
        when(resolver.resolve(jwt)).thenReturn(brand);
        var end = date.plusSeconds(86400);
        when(repo.analytics(brand, date, end)).thenReturn(List.of(row));
        var api = new AnalyticsController(repo, resolver);
        var overview = api.overview(jwt,date,end);
        assertEquals(1, overview.getTotalMentions());
        assertEquals(1, overview.getMentionsWithoutDate());
        assertEquals("lenta.ru", overview.getTopDomains().getFirst().getDomain());
        assertEquals(1, overview.getBySource().getFirst().getPositive());
        var series = api.timeseries(jwt,"day","publishedAt",date,end);
        assertEquals(2,series.getPoints().size());
        assertEquals(1,series.getPoints().getFirst().getPositive());
        assertEquals(0,series.getPoints().getLast().getTotal());
        assertThrows(ResponseStatusException.class, () -> api.overview(jwt,end,date));
    }

    @Test void detailRequiresOwner() {
        when(resolver.resolve(jwt)).thenReturn(brand);
        var id = UUID.randomUUID();
        assertEquals(404, new MentionController(repo,resolver).detail(jwt,id).getStatusCode().value());
        verify(repo).findByIdAndBrandId(id, brand);
    }

    @Test void kafkaJsonAndKey() {
        var handler = mock(MentionProcessingService.class);
        var mapper = JsonMapper.builder().build();
        var consumer = new RawMentionConsumer(handler,mapper,mock(Validator.class));
        byte[] body = mapper.writeValueAsBytes(rss());
        consumer.consume(new ConsumerRecord<>("raw-mentions",0,0L,brand.toString(),body));
        verify(handler).process(argThat(m -> job.equals(m.getJobId()) && date.equals(m.getCollectedAt())));
        assertThrows(IllegalArgumentException.class, () ->
                consumer.consume(new ConsumerRecord<>("raw-mentions",0,1L,"wrong",body)));
    }

    @Test void predictionAndOwnerOverHttp() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/predict", ex -> {
            byte[] body = "{\"label\":\"POSITIVE\",\"score\":0.95,\"modelVersion\":\"test-model\"}".getBytes();
            ex.getResponseHeaders().add("Content-Type","application/json");
            ex.sendResponseHeaders(200,body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.createContext("/brands/me", ex -> {
            byte[] body = ("{\"brandId\":\""+brand+"\",\"other\":1}").getBytes();
            ex.getResponseHeaders().add("Content-Type","application/json");
            ex.sendResponseHeaders("Bearer demo".equals(ex.getRequestHeaders().getFirst("Authorization")) ? 200 : 401,body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:"+server.getAddress().getPort();
            var analyzer = new SentimentAnalyzer(RestClient.builder(),2000,url,"хороший","плохой");
            assertEquals("test-model",analyzer.analyze("Тест").getModelVersion());
            when(jwt.getTokenValue()).thenReturn("demo");
            assertEquals(brand,new BrandResolver(RestClient.builder(),url).resolve(jwt));
        } finally {
            server.stop(0);
        }
    }
}
