package com.brandanalytics.collectionservice.models.monitorings;

import com.brandanalytics.collectionservice.models.Brand;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "monitoring_configs")
public class MonitoringConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id", nullable = false, unique = true)
    private Brand brand;

    @Column(name = "interval_minutes")
    private Integer intervalMinutes;

    @Column(name = "monitoring_active", nullable = false)
    private boolean monitoringActive = true;

    @Column(name = "last_covered_until")
    private Instant lastCoveredUntil;

    @Column(name = "next_run_at")
    private Instant nextRunAt;

    @Column(name = "monitoring_started_at", nullable = false)
    private Instant monitoringStartedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
