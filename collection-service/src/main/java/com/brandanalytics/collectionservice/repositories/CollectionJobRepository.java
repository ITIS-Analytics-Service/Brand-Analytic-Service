package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJob;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollectionJobRepository extends JpaRepository<CollectionJob, UUID> {

    Page<CollectionJob> findAllByBrand_Id(UUID brandId, Pageable pageable);

    Page<CollectionJob> findAllByBrand_IdAndStatus(UUID brandId, CollectionJobStatus status, Pageable pageable);

    boolean existsByBrand_IdAndStatusIn(UUID brandId, Collection<CollectionJobStatus> status);

    Optional<CollectionJob> findByIdAndBrand_Id(UUID id, UUID brandId);

    Page<CollectionJob> findAllByStatusOrderByCreatedAtAsc(
            CollectionJobStatus status,
            Pageable pageable
    );

    @Modifying
    @Query("""
        update CollectionJob job
        set job.status = :newStatus,
            job.startedAt = :startedAt
        where job.id = :jobId
            and job.status = :expectedStatus
    """)
    int claimJob(
            @Param("jobId") UUID jobId,
            @Param("expectedStatus") CollectionJobStatus expectedStatus,
            @Param("newStatus") CollectionJobStatus newStatus,
            @Param("startedAt") Instant startedAt
    );

    @Modifying
    @Query("""
    update CollectionJob job
    set job.status = :pendingStatus,
        job.startedAt = null
    where job.id = :jobId
        and job.status = :runningStatus
    """)
    int releaseClaim(
            @Param("jobId") UUID jobId,
            @Param("pendingStatus") CollectionJobStatus pendingStatus,
            @Param("runningStatus") CollectionJobStatus runningStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    select job
    from CollectionJob job
    where job.id = :jobId
    """)
    Optional<CollectionJob> findByIdForUpdate(
            @Param("jobId") UUID jobId
    );

    @Query("""
    select job.id
    from CollectionJob job
    where job.status = :status
    """)
    List<UUID> findIdsByStatus(
            @Param("status") CollectionJobStatus status
    );
}
