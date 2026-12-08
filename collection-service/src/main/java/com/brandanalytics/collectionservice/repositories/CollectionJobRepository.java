package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJob;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollectionJobRepository extends JpaRepository<CollectionJob, UUID> {

    Page<CollectionJob> findAllByBrand_Id(UUID brandId, Pageable pageable);

    Page<CollectionJob> findAllByBrand_IdAndStatus(UUID brandId, CollectionJobStatus status, Pageable pageable);

    boolean existsByBrand_IdAndStatusIn(UUID brandId, Collection<CollectionJobStatus> status);

    Optional<CollectionJob> findByIdAndBrand_Id(UUID id, UUID brandId);
}
