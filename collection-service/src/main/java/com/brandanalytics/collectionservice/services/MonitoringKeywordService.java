package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringKeywordResponse;
import com.brandanalytics.collectionservice.models.MonitoringKeyword;

import java.util.List;
import java.util.UUID;

public interface MonitoringKeywordService {

    List<MonitoringKeywordResponse> getMyKeywords(UUID userId);

    List<MonitoringKeywordResponse> updateMyKeywords(UUID userId, MonitoringKeywordRequest request);
}
