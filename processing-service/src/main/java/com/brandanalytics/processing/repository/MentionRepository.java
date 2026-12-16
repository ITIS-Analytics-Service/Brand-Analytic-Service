package com.brandanalytics.processing.repository;

import com.brandanalytics.processing.entity.Mention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MentionRepository extends JpaRepository<Mention, UUID>,
        JpaSpecificationExecutor<Mention> {

    boolean existsByBrandIdAndSourceIdAndExternalId(UUID brandId, String sourceId, String externalId);

    boolean existsByBrandIdAndSourceIdAndUrl(UUID brandId, String sourceId, String url);

    Optional<Mention> findByIdAndBrandId(UUID id, UUID brandId);

    @Query("""
            SELECT COUNT(m) FROM Mention m
            WHERE m.brandId = :brandId
              AND m.publishedAt IS NULL
            """)
    long countMentionsWithoutDate(@Param("brandId") UUID brandId);

    @Query("""
            SELECT MIN(m.publishedAt), MAX(m.publishedAt)
            FROM Mention m
            WHERE m.brandId = :brandId
              AND m.publishedAt IS NOT NULL
            """)
    Object[] findDataCoverage(@Param("brandId") UUID brandId);

    long countByBrandIdAndPublishedAtBetween(UUID brandId, Instant from, Instant to);
}
