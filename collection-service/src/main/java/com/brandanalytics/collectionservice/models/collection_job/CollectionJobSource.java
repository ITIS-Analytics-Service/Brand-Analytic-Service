package com.brandanalytics.collectionservice.models.collection_job;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "collection_job_sources")
public class CollectionJobSource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private CollectionJob job;

    @Column(name = "source_code", length = 50, nullable = false)
    private String sourceCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    private CollectionJobSourceStatus status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Builder.Default
    @Column(name = "mentions_found", nullable = false)
    private Integer mentionsFound = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
}