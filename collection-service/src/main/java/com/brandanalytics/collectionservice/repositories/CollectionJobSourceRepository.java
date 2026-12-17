package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollectionJobSourceRepository extends JpaRepository<CollectionJobSource, UUID> {

    List<CollectionJobSource> findAllByJob_Id(UUID jobId);

    Optional<CollectionJobSource> findByJob_IdAndSourceCode(UUID jobId, String sourceCode);

}
