package com.brandanalytics.collectionservice.dto.responses;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSourceStatus;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobTrigger;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CollectionJobDetailsResponse(
        UUID id,
        CollectionJobTrigger trigger,
        CollectionJobStatus status,
        Instant requestedSince,
        Instant requestedUntil,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String errorMessage,
        List<SourceResult> sources
) {

    public record SourceResult(
            String sourceCode,
            CollectionJobSourceStatus status,
            Instant startedAt,
            Instant finishedAt,
            Integer mentionsFound,
            String errorMessage
    ) {}
}
