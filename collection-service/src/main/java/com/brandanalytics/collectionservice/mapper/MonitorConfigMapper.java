package com.brandanalytics.collectionservice.mapper;

import com.brandanalytics.collectionservice.dto.responses.MonitoringConfigResponse;
import com.brandanalytics.collectionservice.models.Brand;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MonitorConfigMapper {


    public MonitoringConfigResponse toDto(MonitoringConfig config, List<String> selectedSources) {
        Brand brand = config.getBrand();
        return new MonitoringConfigResponse(
                config.getId(),
                brand.getId(),
                brand.getName(),
                config.getIntervalMinutes(),
                config.isMonitoringActive(),
                selectedSources,
                config.getLastCoveredUntil(),
                config.getNextRunAt(),
                config.getMonitoringStartedAt(),
                config.getCreatedAt(),
                config.getUpdatedAt()
        );
    }
}
