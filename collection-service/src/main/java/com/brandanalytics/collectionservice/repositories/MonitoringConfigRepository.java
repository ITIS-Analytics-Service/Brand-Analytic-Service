package com.brandanalytics.collectionservice.repositories;

import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitoringConfigRepository extends JpaRepository<MonitoringConfig, UUID> {

    Optional<MonitoringConfig> findByBrand_UserId(UUID brandUserId);

    boolean existsByBrand_UserId(UUID brandUserId);

    @Query("""
        select config.id
        from MonitoringConfig config
        where config.monitoringActive = true
                and config.intervalMinutes is not null
                and config.nextRunAt is not null
                and config.nextRunAt <= :now
        """)
    List<UUID> findDueConfigIds(@Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select config
        from MonitoringConfig config
        where config.id = :id
        """)
    Optional<MonitoringConfig> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    select config
    from MonitoringConfig config
    where config.brand.userId = :userId
    """)
    Optional<MonitoringConfig> findByBrandUserIdForUpdate(
            @Param("userId") UUID userId
    );

    Optional<MonitoringConfig> findByBrand_Id(UUID brandId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    select config
    from MonitoringConfig config
    where config.brand.id = :brandId
    """)
    Optional<MonitoringConfig> findByBrandIdForUpdate(
            @Param("brandId") UUID brandId
    );
}
