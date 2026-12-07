package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MonitoringConfigRepository extends JpaRepository<MonitoringConfig, UUID> {

    Optional<MonitoringConfig> findByBrand_UserId(UUID brandUserId);

    boolean existsByBrand_UserId(UUID brandUserId);
}
