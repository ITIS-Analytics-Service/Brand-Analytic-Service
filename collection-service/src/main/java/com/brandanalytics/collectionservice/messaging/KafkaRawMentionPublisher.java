package com.brandanalytics.collectionservice.messaging;

import com.brandanalytics.collectionservice.messaging.events.RawMention;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
public class KafkaRawMentionPublisher implements RawMentionPublisher {

    private final KafkaTemplate<String, RawMention> kafkaTemplate;
    private final String topicName;

    public KafkaRawMentionPublisher(
            KafkaTemplate<String, RawMention> kafkaTemplate,
            @Value("${app.kafka.topics.raw-mentions}")
            String topicName) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    @Override
    public void publish(RawMention mention) {
        String key = mention.brandId().toString();

        try {
            SendResult<String, RawMention> result =
                    kafkaTemplate.send(
                            topicName,
                            key,
                            mention
                    ).get(35, TimeUnit.SECONDS);

            var metadata = result.getRecordMetadata();

            log.info(
                    "RawMention published: eventId={}, jobId={} " +
                            "topic={}, partition={}, offset={}",
                    mention.eventId(),
                    mention.jobId(),
                    metadata.topic(),
                    metadata.partition(),
                    metadata.offset()
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Kafka publishing interrupted for event: "
                            + mention.eventId(),
                    e
            );

        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "Failed to publish RawMention: "
                            + mention.eventId(),
                    e.getCause()
            );

        } catch (TimeoutException e) {
            throw new IllegalStateException(
                    "Kafka publishing timed out for event: "
                            + mention.eventId(),
                    e
            );
        }
    }
}
