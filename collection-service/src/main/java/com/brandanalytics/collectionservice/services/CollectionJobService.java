package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.requests.MonitoringJobRequest;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobDetailsResponse;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobResponse;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CollectionJobService {

    CollectionJobResponse createManualJob(UUID userId, MonitoringJobRequest request);

    boolean createScheduledJob(UUID configId);

    Page<CollectionJobResponse> getMyJobs(
            UUID userId,
            CollectionJobStatus status,
            Pageable pageable
    );

    CollectionJobDetailsResponse getMyJob(
            UUID userId,
            UUID jobId
    );
}
