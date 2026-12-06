package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.Exclusion;
import com.brandanalytics.collectionservice.models.ExclusionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExclusionRepository extends JpaRepository<Exclusion, UUID> {

    List<Exclusion> findAllByBrand_Id(UUID brandId);

    boolean existsByBrand_IdAndTypeAndValue(UUID brandId, ExclusionType type, String value);

    void deleteAllByIdAndBrand_Id(UUID id, UUID brandId);
}
