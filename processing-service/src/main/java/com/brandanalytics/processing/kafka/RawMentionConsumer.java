package com.brandanalytics.processing.kafka;

import com.brandanalytics.processing.dto.RawMention;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import com.brandanalytics.processing.service.MentionProcessingService;

@Component
public class RawMentionConsumer {

    private static final Logger log = LoggerFactory.getLogger(RawMentionConsumer.class);

    private final MentionProcessingService processingService;

    public RawMentionConsumer(MentionProcessingService processingService) {
        this.processingService = processingService;
    }

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(delay = 1000, multiplier = 2, maxDelay = 10_000),
            dltTopicSuffix = "-dlt",
            autoCreateTopics = "true"
    )
    @KafkaListener(
            topics = "raw-mentions",
            groupId = "processing-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(RawMention rawMention,
                        Acknowledgment ack,
                        @Header(KafkaHeaders.RECEIVED_KEY) String key,
                        @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                        @Header(KafkaHeaders.OFFSET) long offset) {
        log.info("Received raw mention: key={}, partition={}, offset={}", key, partition, offset);
        try {
            boolean saved = processingService.process(rawMention);
            if (saved) {
                log.info("Mention processed and saved successfully");
            } else {
                log.info("Mention was a duplicate, skipped");
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process mention: {}", rawMention, e);
            throw e;
        }
    }

    @DltHandler
    public void handleDlt(RawMention rawMention,
                          @Header(KafkaHeaders.RECEIVED_KEY) String key) {
        log.error("Message moved to DLT after all retries. key={}, mention={}", key, rawMention);
    }
}