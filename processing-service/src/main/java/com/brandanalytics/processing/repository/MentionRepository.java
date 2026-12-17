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

    boolean existsByEventId(UUID eventId);

    interface AnalyticsRow {
        Instant getPublishedAt();
        Instant getCollectedAt();
        String getSourceId();
        String getUrl();
        com.brandanalytics.processing.entity.Sentiment getSentiment();
    }

    @Query("""
        select m.publishedAt as publishedAt, m.collectedAt as collectedAt,
               m.sourceId as sourceId, m.url as url, m.sentiment as sentiment
        from Mention m
        where m.brandId = :brandId
          and coalesce(m.publishedAt, m.collectedAt) >= :start
          and coalesce(m.publishedAt, m.collectedAt) < :end
        """)
    java.util.List<AnalyticsRow> analytics(@Param("brandId") UUID brandId,
            @Param("start") Instant start, @Param("end") Instant end);

    java.util.List<AnalyticsRow> findByBrandIdAndCollectedAtGreaterThanEqualAndCollectedAtLessThan(
            UUID brandId, Instant start, Instant end);
}
