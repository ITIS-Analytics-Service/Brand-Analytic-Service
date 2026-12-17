package com.brandanalytics.collectionservice.schedulers;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.repositories.CollectionJobRepository;
import com.brandanalytics.collectionservice.services.CollectionJobStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "app.recovery",
        name = "enabled",
        havingValue = "true"
)
public class CollectionJobRecovery implements SmartInitializingSingleton {

    private static final String RECOVERY_ERROR =
            "Collection job interrupted by application shutdown or restart";

    private final CollectionJobRepository jobRepository;
    private final CollectionJobStateService stateService;

    @Override
    public void afterSingletonsInstantiated() {
        List<UUID> runningJobIds = jobRepository.findIdsByStatus(
                CollectionJobStatus.RUNNING
        );

        if (runningJobIds.isEmpty()) {
            log.info("No interrupted collection jobs found");
            return;
        }

        log.warn(
                "Found {} interrupted collection jobs",
                runningJobIds.size()
        );

        int recoveredJobs = 0;

        for (UUID jobId : runningJobIds) {
            try {
                stateService.failJob(jobId, RECOVERY_ERROR);

                recoveredJobs++;

                log.info(
                        "Interrupted collection job {} processed",
                        jobId
                );
            } catch (Exception e) {
                log.error(
                        "Could not recover collection job {}",
                        jobId,
                        e
                );
            }
        }

        log.info(
                "Collection job recovery finished. Processed: {}/{}",
                recoveredJobs,
                runningJobIds.size()
        );
    }
}
