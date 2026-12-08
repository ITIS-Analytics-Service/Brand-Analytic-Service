package com.brandanalytics.collectionservice.dto;

import java.time.Instant;

public record CollectionPeriod(
        Instant since,
        Instant until
) {
}
