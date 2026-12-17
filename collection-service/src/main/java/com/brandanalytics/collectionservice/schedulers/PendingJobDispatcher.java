package com.brandanalytics.collectionservice.schedulers;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJob;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.repositories.CollectionJobRepository;
import com.brandanalytics.collectionservice.services.CollectionJobClaimService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

@Slf4j
@Component
@RequiredArgsConstructor
public class PendingJobDispatcher {

    private final CollectionJobRepository collectionJobRepository;
    private final CollectionJobClaimService claimService;
    private final CollectionJobExecutor jobExecutor;

    @Scheduled(fixedDelayString = "${app.scheduler.pending-jobs-delay-ms}")
    public void dispatchPendingJobs() {
        int availableSlots = jobExecutor.getAvailableSlots();

        if (availableSlots == 0) {
            return;
        }

        List<CollectionJob> pendingJobs = collectionJobRepository
                .findAllByStatusOrderByCreatedAtAsc(
                        CollectionJobStatus.PENDING,
                        PageRequest.of(0, availableSlots)
                )
                .getContent();

        for (CollectionJob job: pendingJobs) {
            if (!jobExecutor.hasCapacity()) {
                break;
            }

            UUID jobId = job.getId();

            if (!claimService.claim(jobId)) {
                continue;
            }

            try {
                jobExecutor.execute(jobId);
                log.info("Collection job {} dispatched", jobId);
            } catch (RejectedExecutionException e) {
                try {
                    claimService.release(jobId);
                } catch (Exception releaseEx) {
                    log.error("Failed to release claim for job {}", jobId, releaseEx);
                }
                log.warn("Could not dispatch collection job {}. Returned to PENDING", jobId, e);
            }

        }
    }

}
