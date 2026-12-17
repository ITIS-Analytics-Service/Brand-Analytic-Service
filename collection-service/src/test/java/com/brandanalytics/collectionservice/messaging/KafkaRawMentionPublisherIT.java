package com.brandanalytics.collectionservice.messaging;

import com.brandanalytics.collectionservice.config.KafkaTopicConfig;
import com.brandanalytics.collectionservice.messaging.events.RawMention;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest(
        classes = KafkaRawMentionPublisherIT.KafkaTestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.kafka.bootstrap-servers=localhost:9092",
                "app.kafka.topics.raw-mentions=raw-mentions-it"
        }
)
class KafkaRawMentionPublisherIT {

    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration(KafkaAutoConfiguration.class)
    @Import({
            KafkaTopicConfig.class,
            KafkaRawMentionPublisher.class
    })
    static class KafkaTestConfig {
    }

    @Autowired
    private KafkaRawMentionPublisher publisher;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${app.kafka.topics.raw-mentions}")
    private String topic;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldPublishRawMentionToKafka() {
        RawMention mention = createRawMention();

        try (KafkaConsumer<String, String> consumer = createConsumer()) {

            assignPartitions(consumer);

            publisher.publish(mention);

            ConsumerRecord<String, String> record =
                    waitForMessage(consumer, mention.eventId());

            System.out.println("Topic: " + record.topic());
            System.out.println("Partition: " + record.partition());
            System.out.println("Offset: " + record.offset());
            System.out.println("Key: " + record.key());
            System.out.println("Value: " + record.value());

            assertThat(record.topic())
                    .isEqualTo(topic);

            assertThat(record.key())
                    .isEqualTo(mention.brandId().toString());

            assertThat(record.headers().lastHeader("__TypeId__"))
                    .isNull();

            RawMention received = jsonMapper.readValue(
                    record.value(),
                    RawMention.class
            );

            assertThat(received)
                    .isEqualTo(mention);
        }
    }

    private RawMention createRawMention() {
        return new RawMention(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "rss",
                "test-publication-123",
                "https://example.com/news/123",
                "Яндекс представил новый сервис",
                "Компания Яндекс представила новый сервис аналитики.",
                "Иван Иванов",
                Instant.parse("2026-12-17T12:00:00Z"),
                Instant.parse("2026-12-17T12:30:00Z")
        );
    }

    private KafkaConsumer<String, String> createConsumer() {
        return new KafkaConsumer<>(
                Map.of(
                        ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                        bootstrapServers,

                        ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                        false
                ),
                new StringDeserializer(),
                new StringDeserializer()
        );
    }

    private void assignPartitions(
            KafkaConsumer<String, String> consumer
    ) {
        List<TopicPartition> partitions =
                consumer.partitionsFor(topic, Duration.ofSeconds(10))
                        .stream()
                        .map(info -> new TopicPartition(
                                info.topic(),
                                info.partition()
                        ))
                        .toList();

        assertThat(partitions).hasSize(3);

        consumer.assign(partitions);

        consumer.endOffsets(partitions, Duration.ofSeconds(10))
                .forEach(consumer::seek);
    }

    private ConsumerRecord<String, String> waitForMessage(
            KafkaConsumer<String, String> consumer,
            UUID eventId
    ) {
        long deadline = System.nanoTime()
                + Duration.ofSeconds(10).toNanos();

        while (System.nanoTime() < deadline) {
            var records = consumer.poll(Duration.ofMillis(500));

            for (ConsumerRecord<String, String> record : records) {
                String receivedEventId = jsonMapper
                        .readTree(record.value())
                        .path("eventId")
                        .asString();

                if (eventId.toString().equals(receivedEventId)) {
                    return record;
                }
            }
        }

        throw new AssertionError(
                "Kafka message not received for eventId: " + eventId
        );
    }

}