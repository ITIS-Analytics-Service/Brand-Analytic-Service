package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSourceStatus;

import java.util.UUID;

public interface CollectionJobStateService {

    boolean startSource(UUID jobId, String sourceCode);

    void completeSource(UUID jobId, String sourceCode, int mentionsFound);

    void failSource(UUID jobId, String sourceCode, String errorMessage);

    void finishJob(UUID jobId);

    void failJob(UUID jobId, String errorMessage);

    CollectionJobSourceStatus getSourceStatus(UUID jobId, String sourceCode);
}
