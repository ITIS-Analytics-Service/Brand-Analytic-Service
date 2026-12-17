package com.brandanalytics.collectionservice.collectors;

import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;

import java.util.UUID;

public interface Collector {

    String sourceCode();

    int collect(
            UUID jobId,
            UUID brandId,
            CollectionRequest request,
            RawMentionConsumer consumer
    );
}
