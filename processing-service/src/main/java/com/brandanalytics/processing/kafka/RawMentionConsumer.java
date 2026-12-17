package com.brandanalytics.processing.kafka;

import com.brandanalytics.processing.dto.RawMention;
import com.brandanalytics.processing.service.MentionProcessingService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class RawMentionConsumer {
    private final MentionProcessingService processing;
    private final ObjectMapper mapper;
    private final Validator validator;

    @RetryableTopic(
            attempts = "4",
            backOff = @BackOff(delay = 1000, multiplier = 2, maxDelay = 10000),
            numPartitions = "3", replicationFactor = "1",
            kafkaTemplate = "kafkaTemplate", dltTopicSuffix = "-dlt"
    )
    @KafkaListener(topics = "raw-mentions", groupId = "processing-service")
    public void consume(ConsumerRecord<String, byte[]> record) {
        // Decode inside the listener so even malformed JSON can reach the DLT.
        RawMention raw = mapper.readValue(record.value(), RawMention.class);
        if (raw == null || !validator.validate(raw).isEmpty()
                || !raw.getBrandId().toString().equals(record.key())) {
            throw new IllegalArgumentException("Invalid raw mention or brand key");
        }
        boolean saved = processing.process(raw);
        log.info("eventId={} jobId={} saved={}", raw.getEventId(), raw.getJobId(), saved);
    }

    @DltHandler
    public void handleDlt(ConsumerRecord<String, byte[]> record) {
        log.error("DLT topic={} partition={} offset={}",
                record.topic(), record.partition(), record.offset());
    }
}
