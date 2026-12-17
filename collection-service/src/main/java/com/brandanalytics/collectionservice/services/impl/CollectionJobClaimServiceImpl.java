package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.repositories.CollectionJobRepository;
import com.brandanalytics.collectionservice.services.CollectionJobClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CollectionJobClaimServiceImpl implements CollectionJobClaimService {

    private final CollectionJobRepository collectionJobRepository;

    @Transactional
    @Override
    public boolean claim(UUID jobId) {
        return collectionJobRepository.claimJob(
                jobId,
                CollectionJobStatus.PENDING,
                CollectionJobStatus.RUNNING,
                Instant.now()
        ) == 1;
    }

    @Transactional
    @Override
    public boolean release(UUID jobId) {
        return collectionJobRepository.releaseClaim(
                jobId,
                CollectionJobStatus.PENDING,
                CollectionJobStatus.RUNNING
        ) == 1;
    }
}
