package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.Brand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BrandRepository extends JpaRepository<Brand, UUID> {

    Optional<Brand> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}
