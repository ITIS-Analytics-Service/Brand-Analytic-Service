package com.brandanalytics.collectionservice.schedulers;

import com.brandanalytics.collectionservice.repositories.MonitoringConfigRepository;
import com.brandanalytics.collectionservice.services.CollectionJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonitoringScheduler {

    private final MonitoringConfigRepository monitoringConfigRepository;
    private final CollectionJobService collectionJobService;

    @Scheduled(
            fixedDelayString = "${app.scheduler.monitoring-delay-ms}"
    )
    public void scheduleMonitoringJobs() {
        Instant now = Instant.now();

        List<UUID> configIds =
                monitoringConfigRepository.findDueConfigIds(now);

        if (configIds.isEmpty()) {
            return;
        }

        log.info(
                "Found {} monitoring configurations due for collection",
                configIds.size()
        );

        int createdJobs = 0;

        for (UUID configId : configIds) {
            try {
                boolean created = collectionJobService.createScheduledJob(configId);

                if (created) {
                    createdJobs++;
                }
            } catch (Exception e) {
                log.error(
                        "Failed to create scheduled job for config {}",
                        configId,
                        e
                );
            }
        }

        log.info(
                "Scheduled monitoring completed. Configurations: {}, created jobs: {}",
                configIds.size(),
                createdJobs
        );
    }

}
