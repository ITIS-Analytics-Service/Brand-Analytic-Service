package com.brandanalytics.collectionservice.messaging.events;

import java.time.Instant;
import java.util.UUID;

public record RawMention(
        UUID eventId,
        UUID jobId,
        UUID brandId,
        String sourceId,
        String externalId,

        String url,
        String title,
        String text,
        String author,
        Instant publishedAt,
        Instant collectedAt
) {
}
