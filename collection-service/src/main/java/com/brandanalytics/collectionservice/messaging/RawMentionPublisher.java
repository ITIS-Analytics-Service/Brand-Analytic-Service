package com.brandanalytics.collectionservice.messaging;

import com.brandanalytics.collectionservice.messaging.events.RawMention;

@FunctionalInterface
public interface RawMentionPublisher {

    void publish(RawMention mention);
}
