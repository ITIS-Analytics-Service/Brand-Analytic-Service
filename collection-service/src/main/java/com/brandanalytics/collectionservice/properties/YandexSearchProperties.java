package com.brandanalytics.collectionservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.search.yandex")
public record YandexSearchProperties(
        String baseUrl,
        String apiKey,
        String folderId,
        String searchType,
        String region,
        int groupsOnPage,
        Duration connectTimeout,
        Duration readTimeout
) {
}
