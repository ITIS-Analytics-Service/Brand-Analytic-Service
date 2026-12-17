package com.brandanalytics.collectionservice.dto.responses;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MonitoringConfigResponse(
        UUID id,
        UUID brandId,
        String brandName,
        Integer intervalMinutes,
        boolean monitoringActive,
        List<String> selectedSources,
        Instant lastCoveredUntil,
        Instant nextRunAt,
        Instant monitoringStartedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
