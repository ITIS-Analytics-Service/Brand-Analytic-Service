package com.brandanalytics.collectionservice.messaging;

import com.brandanalytics.collectionservice.messaging.events.RawMention;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingRawMentionPublisher implements RawMentionPublisher {

    @Override
    public void publish(RawMention mention) {
        log.info(
                "Raw mention collected: eventId={}, jobId={}, sourceId={}, url={}",
                mention.eventId(),
                mention.jobId(),
                mention.sourceId(),
                mention.url()
        );
    }
}
