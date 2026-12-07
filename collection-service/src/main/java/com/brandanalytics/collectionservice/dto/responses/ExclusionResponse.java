package com.brandanalytics.collectionservice.dto.responses;

import com.brandanalytics.collectionservice.models.ExclusionType;

import java.time.Instant;
import java.util.UUID;

public record ExclusionResponse(
        UUID id,
        ExclusionType type,
        String value,
        Instant createdAt
) {
}
