package com.brandanalytics.processing.dto;

import lombok.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class MentionDetailResponse {
    private UUID mentionId;
    private UUID brandId;
    private String sourceId;
    private String externalId;
    private UUID jobId;
    private String url;
    private String title;
    private String text;
    private String author;
    private Instant publishedAt;
    private Instant collectedAt;
    private Instant processedAt;
    private SentimentResult sentiment;
    private List<String> themes;
}
