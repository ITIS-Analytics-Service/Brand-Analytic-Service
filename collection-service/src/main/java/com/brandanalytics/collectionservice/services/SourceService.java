package com.brandanalytics.collectionservice.services;

import com.brandanalytics.collectionservice.dto.responses.SourceResponse;

import java.util.List;

public interface SourceService {

    List<SourceResponse> getAvailableSources();
}
