package com.brandanalytics.collectionservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.search.limits")
public record SearchLimitsProperties(
        int maxRequestsPerJob,
        int maxRequestsPerUserPerDay,
        long minIntervalMillis
) {
}
