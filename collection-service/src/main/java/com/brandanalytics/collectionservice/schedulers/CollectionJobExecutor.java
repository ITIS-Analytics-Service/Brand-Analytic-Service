package com.brandanalytics.collectionservice.schedulers;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.*;

@Component
public class CollectionJobExecutor {

    private final ExecutorService executor;
    private final Semaphore semaphore;
    private final CollectionJobProcessor processor;

    public CollectionJobExecutor(
            @Value("${app.concurrency.max_jobs:5}") int maxConcurrentJobs,
            CollectionJobProcessor processor
    ) {
        if (maxConcurrentJobs <= 0) {
            throw new IllegalArgumentException(
                    "Maximum concurrent jobs must be positive"
            );
        }

        this.executor = Executors.newVirtualThreadPerTaskExecutor();
        this.semaphore = new Semaphore(maxConcurrentJobs);
        this.processor = processor;
    }

    public boolean hasCapacity() {
        return semaphore.availablePermits() > 0;
    }

    public void execute(UUID jobId) {
        if (!semaphore.tryAcquire()) {
            throw new RejectedExecutionException(
                    "Maximum number of concurrent jobs reached"
            );
        }

        try {
            executor.submit(() -> {
                try {
                    processor.process(jobId);
                } finally {
                    semaphore.release();
                }
            });
        } catch (RejectedExecutionException e) {
            semaphore.release();
            throw e;
        }
    }

    public int getAvailableSlots() {
        return semaphore.availablePermits();
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();

        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
