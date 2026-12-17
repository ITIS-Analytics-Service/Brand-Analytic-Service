package com.brandanalytics.collectionservice.schedulers;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

class CollectionJobExecutorTest {

    private JobProcessor processor;
    private CollectionJobExecutor executor;

    @BeforeEach
    void setUp() {
        processor = mock(JobProcessor.class);

        executor = new CollectionJobExecutor(2, processor);
    }

    @AfterEach
    void tearDown() {
        executor.shutdown();
    }

    @Test
    void shouldHaveAllSlotsAvailableInitially() {
        assertThat(executor.getAvailableSlots()).isEqualTo(2);
        assertThat(executor.hasCapacity()).isTrue();
    }

    @Test
    void shouldExecuteJobsConcurrently() throws Exception {
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        doAnswer(invocation -> {
            started.countDown();
            release.await(10, TimeUnit.SECONDS);
            return null;
        }).when(processor).process(any(UUID.class));

        try {
            executor.execute(UUID.randomUUID());
            executor.execute(UUID.randomUUID());

            assertThat(started.await(5, TimeUnit.SECONDS))
                    .isTrue();

            assertThat(executor.getAvailableSlots())
                    .isZero();

            assertThat(executor.hasCapacity())
                    .isFalse();
        } finally {
            release.countDown();
        }
    }

    @Test
    void shouldRejectJobWhenAllSlotsAreOccupied() throws Exception {
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        doAnswer(invocation -> {
            started.countDown();
            release.await(10, TimeUnit.SECONDS);
            return null;
        }).when(processor).process(any(UUID.class));

        try {
            executor.execute(UUID.randomUUID());
            executor.execute(UUID.randomUUID());

            assertThat(started.await(5, TimeUnit.SECONDS))
                    .isTrue();

            assertThatThrownBy(
                    () -> executor.execute(UUID.randomUUID())
            ).isInstanceOf(RejectedExecutionException.class);

        } finally {
            release.countDown();
        }
    }

    @Test
    void shouldReleaseSlotAfterSuccessfulExecution() throws Exception {
        CountDownLatch completed = new CountDownLatch(1);

        doAnswer(invocation -> {
            completed.countDown();
            return null;
        }).when(processor).process(any(UUID.class));

        executor.execute(UUID.randomUUID());

        assertThat(completed.await(5, TimeUnit.SECONDS))
                .isTrue();

        awaitAvailableSlots(2);

        assertThat(executor.getAvailableSlots())
                .isEqualTo(2);
    }

    @Test
    void shouldReleaseSlotAfterException() throws Exception {
        CountDownLatch started = new CountDownLatch(1);

        doAnswer(invocation -> {
            started.countDown();
            throw new IllegalStateException("Test failure");
        }).when(processor).process(any(UUID.class));

        executor.execute(UUID.randomUUID());

        assertThat(started.await(5, TimeUnit.SECONDS))
                .isTrue();

        awaitAvailableSlots(2);

        assertThat(executor.getAvailableSlots())
                .isEqualTo(2);
    }

    @Test
    void shouldExecuteJobInVirtualThread() throws Exception {
        AtomicBoolean virtualThread = new AtomicBoolean(false);
        CountDownLatch completed = new CountDownLatch(1);

        doAnswer(invocation -> {
            virtualThread.set(Thread.currentThread().isVirtual());

            completed.countDown();

            return null;
        }).when(processor).process(any(UUID.class));

        executor.execute(UUID.randomUUID());

        assertThat(completed.await(5, TimeUnit.SECONDS))
                .isTrue();

        assertThat(virtualThread.get()).isTrue();
    }

    @Test
    void shouldRejectInvalidConcurrencyLimit() {
        assertThatThrownBy(
                () -> new CollectionJobExecutor(0, processor)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private void awaitAvailableSlots(int expected)
            throws InterruptedException {

        long deadline = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        while (System.nanoTime() < deadline) {
            if (executor.getAvailableSlots() == expected) {
                return;
            }

            Thread.sleep(10);
        }

        throw new AssertionError(
                "Expected available slots: " + expected
                        + ", actual: " + executor.getAvailableSlots()
        );
    }
}