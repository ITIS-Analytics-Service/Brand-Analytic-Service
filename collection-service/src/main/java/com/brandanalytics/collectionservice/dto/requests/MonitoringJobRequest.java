package com.brandanalytics.collectionservice.dto.requests;

import java.time.Instant;

public record MonitoringJobRequest(
        Instant since,
        Instant until
) {
}
