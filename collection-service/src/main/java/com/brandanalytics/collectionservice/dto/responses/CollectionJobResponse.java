package com.brandanalytics.collectionservice.dto.responses;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobTrigger;

import java.time.Instant;
import java.util.UUID;

public record CollectionJobResponse(
        UUID id,
        CollectionJobTrigger trigger,
        CollectionJobStatus status,
        Instant requestedSince,
        Instant requestedUntil,
        Instant createdAt,
        Links links
) {

    public record Links(String self) {}
}
