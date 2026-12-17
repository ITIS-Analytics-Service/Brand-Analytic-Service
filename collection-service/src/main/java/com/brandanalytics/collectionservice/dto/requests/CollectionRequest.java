package com.brandanalytics.collectionservice.dto.requests;

import java.time.Instant;
import java.util.List;

public record CollectionRequest(
        Instant since,
        Instant until,
        List<MonitoringKeywordRequest.KeywordItem> keywords,
        List<ExclusionRequest> exclusions
) {

    public CollectionRequest {
        keywords = List.copyOf(keywords);
        exclusions = List.copyOf(exclusions);
    }

    public boolean containsPublicationTime(Instant publishedAt) {
        if (publishedAt == null) {
            return false;
        }

        return !publishedAt.isBefore(since)
                && publishedAt.isBefore(until);
    }
}
