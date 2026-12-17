package com.brandanalytics.collectionservice.schedulers;

import com.brandanalytics.collectionservice.collectors.Collector;
import com.brandanalytics.collectionservice.collectors.CollectorRegistry;
import com.brandanalytics.collectionservice.dto.CollectionJobContext;
import com.brandanalytics.collectionservice.messaging.RawMentionPublisher;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSource;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSourceStatus;
import com.brandanalytics.collectionservice.services.CollectionJobContextService;
import com.brandanalytics.collectionservice.services.CollectionJobStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobProcessorImpl implements JobProcessor {

    private final CollectionJobContextService contextService;
    private final CollectionJobStateService stateService;
    private final CollectorRegistry collectorRegistry;
    private final RawMentionPublisher rawMentionPublisher;

    @Override
    public void process(UUID jobId) {
        try {
            processJob(jobId);
        } catch (Exception e) {
            log.error(
                    "Unexpected error while processing collection job {}",
                    jobId,
                    e
            );

            try {
                stateService.failJob(
                        jobId,
                        getErrorMessage(e)
                );
            } catch (Exception stateException) {
                log.error(
                        "Failed to mark collection job {} as FAILED",
                        jobId,
                        stateException
                );
            }
        }
    }

    private void processJob(UUID jobId) {
        log.info("Starting collection job: {}", jobId);

        CollectionJobContext context = contextService.load(jobId);

        for (CollectionJobSource source: context.sources()) {
            String sourceCode = source.getSourceCode();

            if (!stateService.startSource(jobId, sourceCode)) {

                var status = stateService.getSourceStatus(jobId, sourceCode);

                if (status == CollectionJobSourceStatus.COMPLETED
                        || status == CollectionJobSourceStatus.FAILED) {
                    log.info(
                            "Source {} already finished with status {}. Skipping",
                            sourceCode,
                            status
                    );
                    continue;
                }

                throw new IllegalStateException(
                        "Could not start source " + sourceCode
                                + " for job " + jobId
                                + ". Current status: " + status
                );
            }

            try {
                Collector collector = collectorRegistry.find(sourceCode)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "No collector registered for source: " + sourceCode
                        ));

                int mentionsFound = collector.collect(
                        context.jobId(),
                        context.brandId(),
                        context.request(),
                        rawMentionPublisher::publish
                );

                stateService.completeSource(
                        jobId,
                        sourceCode,
                        mentionsFound
                );

                log.info(
                        "Source {} completed for job {}. Mentions found: {}",
                        sourceCode,
                        jobId,
                        mentionsFound
                );
            } catch (Exception e) {
                log.error(
                        "Source {} failed for job {}",
                        sourceCode,
                        jobId,
                        e
                );

                stateService.failSource(
                        jobId,
                        sourceCode,
                        getErrorMessage(e)
                );
            }
        }

        stateService.finishJob(jobId);

        log.info("Collection job {} finished", jobId);
    }

    private String getErrorMessage(Exception e) {
        String message = e.getMessage();

        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }

        return message.length() > 2000
                ? message.substring(0, 2000)
                : message;
    }
}
