package com.brandanalytics.collectionservice.collectors;

import com.brandanalytics.collectionservice.messaging.events.RawMention;

@FunctionalInterface
public interface RawMentionConsumer {

    void accept(RawMention mention);

}

