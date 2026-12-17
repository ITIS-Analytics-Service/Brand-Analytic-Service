package com.brandanalytics.collectionservice.dto.rss;

import java.time.Instant;

public record RssPublication(
        String externalId,
        String url,
        String title,
        String text,
        String author,
        Instant publishedAt
) {
}
