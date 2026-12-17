package com.brandanalytics.collectionservice.dto.websearch;

public record YandexSearchRequest(
        Query query,
        GroupSpec groupSpec,
        String region,
        String l10n,
        String folderId,
        String responseFormat
) {

    public record Query(
            String searchType,
            String queryText,
            String familyMode,
            String page,
            String fixTypoMode
    ) {}

    public record GroupSpec(
            String groupsOnPage
    ) {}
}
