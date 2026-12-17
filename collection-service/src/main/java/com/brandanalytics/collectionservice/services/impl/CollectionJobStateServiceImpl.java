package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.models.collection_job.*;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import com.brandanalytics.collectionservice.repositories.CollectionJobRepository;
import com.brandanalytics.collectionservice.repositories.CollectionJobSourceRepository;
import com.brandanalytics.collectionservice.repositories.MonitoringConfigRepository;
import com.brandanalytics.collectionservice.services.CollectionJobStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CollectionJobStateServiceImpl implements CollectionJobStateService {

    private final CollectionJobRepository jobRepository;

    private final CollectionJobSourceRepository jobSourceRepository;

    private final MonitoringConfigRepository monitoringConfigRepository;

    @Transactional
    @Override
    public boolean startSource(UUID jobId, String sourceCode) {
        CollectionJobSource source = findSource(jobId, sourceCode);

        if (source.getStatus() != CollectionJobSourceStatus.PENDING) {
            return false;
        }

        source.setStatus(CollectionJobSourceStatus.RUNNING);
        source.setStartedAt(Instant.now());
        source.setErrorMessage(null);

        jobSourceRepository.save(source);
        return true;
    }

    @Transactional
    @Override
    public void completeSource(UUID jobId, String sourceCode, int mentionsFound) {
        if (mentionsFound < 0) {
            throw new IllegalArgumentException(
                    "mentionsFound cannot be negative"
            );
        }

        CollectionJobSource source = findSource(jobId, sourceCode);
        requireRunning(source);

        source.setStatus(CollectionJobSourceStatus.COMPLETED);
        source.setMentionsFound(mentionsFound);
        source.setFinishedAt(Instant.now());

        jobSourceRepository.save(source);
    }

    @Transactional
    @Override
    public void failSource(UUID jobId, String sourceCode, String errorMessage) {
        CollectionJobSource source = findSource(jobId, sourceCode);
        requireRunning(source);

        source.setStatus(CollectionJobSourceStatus.FAILED);
        source.setErrorMessage(errorMessage);
        source.setFinishedAt(Instant.now());

        jobSourceRepository.save(source);
    }

    @Transactional
    @Override
    public void finishJob(UUID jobId) {
        CollectionJob job = jobRepository.findByIdForUpdate(jobId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Collection job not found: " + jobId
                ));

        if (job.getStatus() != CollectionJobStatus.RUNNING) {
            throw new IllegalStateException(
                    "Collection job is not RUNNING: " + jobId
            );
        }

        List<CollectionJobSource> sources = jobSourceRepository
                .findAllByJob_Id(jobId);

        if (sources.isEmpty()) {
            throw new IllegalStateException(
                    "Collection job has no sources: " + jobId
            );
        }

        long completed = sources.stream()
                .filter(source ->
                        source.getStatus() == CollectionJobSourceStatus.COMPLETED)
                .count();

        long failed = sources.stream()
                .filter(source ->
                        source.getStatus() == CollectionJobSourceStatus.FAILED)
                .count();

        if (completed + failed != sources.size()) {
            throw new IllegalStateException(
                    "Not all sources have reached a terminal state: " + jobId
            );
        }

        if (completed == sources.size()) {
            job.setStatus(CollectionJobStatus.COMPLETED);
        } else if (completed > 0) {
            job.setStatus(CollectionJobStatus.PARTIALLY_COMPLETED);
        } else {
            job.setStatus(CollectionJobStatus.FAILED);
        }

        job.setFinishedAt(Instant.now());

        updateLastCoveredUntil(job);

        jobRepository.save(job);
    }

    @Transactional
    @Override
    public void failJob(UUID jobId, String errorMessage) {
        CollectionJob job = jobRepository.findByIdForUpdate(jobId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Collection job not found: " + jobId
                ));

        if (job.getStatus() != CollectionJobStatus.RUNNING) {
            return;
        }

        Instant now = Instant.now();

        List<CollectionJobSource> sources = jobSourceRepository
                .findAllByJob_Id(jobId);

        for (CollectionJobSource source : sources) {
            failUnfinishedSource(source, errorMessage, now);
        }

        job.setStatus(CollectionJobStatus.FAILED);
        job.setErrorMessage(errorMessage);
        job.setFinishedAt(now);

        jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    @Override
    public CollectionJobSourceStatus getSourceStatus(UUID jobId, String sourceCode) {
        return findSource(jobId, sourceCode).getStatus();
    }

    private CollectionJobSource findSource(UUID jobId, String sourceCode) {
        return jobSourceRepository
                .findByJob_IdAndSourceCode(jobId, sourceCode)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Source " + sourceCode +
                        " not found in collection job " + jobId
                ));
    }

    private void requireRunning(CollectionJobSource source) {
        if (source.getStatus() != CollectionJobSourceStatus.RUNNING) {
            throw new IllegalStateException(
                    "Source must be RUNNING before changing its result"
            );
        }
    }

    private void updateLastCoveredUntil(CollectionJob job) {
        if (job.getTriggerType() != CollectionJobTrigger.SCHEDULED
                || job.getStatus() != CollectionJobStatus.COMPLETED) {
            return;
        }

        UUID brandId = job.getBrand().getId();

        MonitoringConfig config = monitoringConfigRepository
                .findByBrandIdForUpdate(brandId)
                .orElseThrow(() -> new IllegalStateException(
                        "Monitoring config not found for brand " + brandId
                ));

        Instant currentCoveredUntil = config.getLastCoveredUntil();
        Instant requestedUntil = job.getRequestedUntil();

        if (currentCoveredUntil == null
                || requestedUntil.isAfter(currentCoveredUntil)) {

            config.setLastCoveredUntil(requestedUntil);
        }
    }

    private void failUnfinishedSource(
            CollectionJobSource source,
            String errorMessage,
            Instant finishedAt
    ) {
        CollectionJobSourceStatus status = source.getStatus();

        if (status != CollectionJobSourceStatus.PENDING
                && status != CollectionJobSourceStatus.RUNNING) {
            return;
        }

        String sourceError = status == CollectionJobSourceStatus.PENDING
                ? "Collection job failed before source execution"
                : errorMessage;

        source.setStatus(CollectionJobSourceStatus.FAILED);
        source.setErrorMessage(sourceError);
        source.setFinishedAt(finishedAt);

    }
}
