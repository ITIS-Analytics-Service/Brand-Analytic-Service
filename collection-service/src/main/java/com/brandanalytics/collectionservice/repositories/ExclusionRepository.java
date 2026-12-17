package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.Exclusion;
import com.brandanalytics.collectionservice.models.ExclusionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExclusionRepository extends JpaRepository<Exclusion, UUID> {

    List<Exclusion> findAllByBrand_Id(UUID brandId);

    Optional<Exclusion> findByIdAndBrand_Id(UUID id, UUID brandId);

    boolean existsByBrand_IdAndTypeAndValue(UUID brandId, ExclusionType type, String value);

    void deleteByIdAndBrand_Id(UUID id, UUID brandId);
}
