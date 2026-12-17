package com.brandanalytics.collectionservice.dto;

import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSource;

import java.util.List;
import java.util.UUID;

public record CollectionJobContext(
        UUID jobId,
        UUID brandId,
        CollectionRequest request,
        List<CollectionJobSource> sources
) {
}
