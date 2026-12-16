package com.brandanalytics.processing.controller;

import com.brandanalytics.processing.dto.MentionDetailResponse;
import com.brandanalytics.processing.dto.MentionResponse;
import com.brandanalytics.processing.dto.SentimentResult;
import com.brandanalytics.processing.entity.Mention;
import com.brandanalytics.processing.entity.Sentiment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.persistence.criteria.Predicate;
import com.brandanalytics.processing.repository.MentionRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/mentions")
public class MentionController {

    private final MentionRepository mentionRepository;

    public MentionController(MentionRepository mentionRepository) {
        this.mentionRepository = mentionRepository;
    }

    @GetMapping
    public Page<MentionResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) List<Sentiment> sentiment,
            @RequestParam(required = false) String sourceId,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Boolean hasDate,
            @PageableDefault(page = 0, size = 20, sort = "publishedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Specification<Mention> spec = buildSpecification(q, sentiment, sourceId, domain, from, to, hasDate);
        return mentionRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @GetMapping("/{mentionId}")
    public ResponseEntity<MentionDetailResponse> detail(@PathVariable UUID mentionId) {
        return mentionRepository.findById(mentionId)
                .map(this::toDetailResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private Specification<Mention> buildSpecification(
            String q, List<Sentiment> sentiments, String sourceId,
            String domain, Instant from, Instant to, Boolean hasDate) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("text")), pattern)
                ));
            }
            if (sentiments != null && !sentiments.isEmpty()) {
                predicates.add(root.get("sentiment").in(sentiments));
            }
            if (sourceId != null && !sourceId.isBlank()) {
                predicates.add(cb.equal(root.get("sourceId"), sourceId));
            }
            if (domain != null && !domain.isBlank()) {
                predicates.add(cb.like(root.get("url"), "%" + domain + "%"));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishedAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("publishedAt"), to));
            }
            if (hasDate != null) {
                predicates.add(hasDate
                        ? cb.isNotNull(root.get("publishedAt"))
                        : cb.isNull(root.get("publishedAt")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private MentionResponse toResponse(Mention m) {
        String snippet = m.getText() != null && m.getText().length() > 200
                ? m.getText().substring(0, 200) + "..."
                : m.getText();
        return new MentionResponse(
                m.getId(), m.getBrandId(), m.getSourceId(), m.getUrl(),
                m.getTitle(), snippet, m.getAuthor(),
                m.getPublishedAt(), m.getCollectedAt(),
                new SentimentResult(m.getSentiment(), m.getSentimentScore(), m.getModelVersion())
        );
    }

    private MentionDetailResponse toDetailResponse(Mention m) {
        return MentionDetailResponse.builder()
                .mentionId(m.getId())
                .brandId(m.getBrandId())
                .sourceId(m.getSourceId())
                .externalId(m.getExternalId())
                .jobId(m.getJobId())
                .url(m.getUrl())
                .title(m.getTitle())
                .text(m.getText())
                .author(m.getAuthor())
                .publishedAt(m.getPublishedAt())
                .collectedAt(m.getCollectedAt())
                .processedAt(m.getProcessedAt())
                .sentiment(new SentimentResult(m.getSentiment(), m.getSentimentScore(), m.getModelVersion()))
                .themes(
                        Optional.ofNullable(m.getTopic())
                                .map(List::of)
                                .orElseGet(List::of)
                )
                .build();
    }
}
