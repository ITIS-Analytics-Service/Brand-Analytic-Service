package com.brandanalytics.collectionservice.dto.requests;

import java.util.List;

public record MonitoringConfigRequest(
        String brandName,
        Integer intervalMinutes,
        Boolean monitoringActive,
        List<String> selectedSources
) {
}
