package com.brandanalytics.collectionservice.models.monitorings;

import com.brandanalytics.collectionservice.models.MatchType;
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
@Table(name = "monitoring_keywords")
public class MonitoringKeyword {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "config_id", nullable = false)
    private MonitoringConfig monitoringConfig;

    @Column(name = "keyword_value", length = 100, nullable = false)
    private String value;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private MatchType matchType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
