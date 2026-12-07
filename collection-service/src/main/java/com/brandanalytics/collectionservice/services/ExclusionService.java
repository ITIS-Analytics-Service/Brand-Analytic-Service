package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.responses.ExclusionResponse;

import java.util.List;
import java.util.UUID;

public interface ExclusionService {

    List<ExclusionResponse> getMyExclusions(UUID userId);

    ExclusionResponse addExclusion(UUID userId, ExclusionRequest request);

    void deleteExclusion(UUID userId, UUID exclusionId);
}
