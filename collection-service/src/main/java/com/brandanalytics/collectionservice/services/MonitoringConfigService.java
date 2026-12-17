package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.requests.MonitoringConfigRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringConfigResponse;

import java.util.UUID;

public interface MonitoringConfigService {

    MonitoringConfigResponse getMyConfig(UUID userId);

    MonitoringConfigResponse updateMyConfig(UUID userId, MonitoringConfigRequest request);

}
