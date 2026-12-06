package com.brandanalytics.collectionservice.dto;

import java.util.List;

public record MonitoringConfigRequest(
        String brandName,
        Integer intervalMinutes,
        Boolean monitoringActive,
        List<String> selectedSources
) {
}
