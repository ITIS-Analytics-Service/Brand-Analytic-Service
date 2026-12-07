package com.brandanalytics.collectionservice.dto.responses;

import com.brandanalytics.collectionservice.models.MatchType;

import java.time.Instant;
import java.util.UUID;

public record MonitoringKeywordResponse(
        UUID id,
        String value,
        MatchType matchType,
        Instant createdAt
) {
}
