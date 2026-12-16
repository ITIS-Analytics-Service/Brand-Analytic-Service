package com.brandanalytics.processing.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsOverviewResponse {

    private Period period;
    private DataCoverage dataCoverage;
    private long totalMentions;
    private long mentionsWithoutDate;
    private Map<String, Long> sentimentBreakdown;
    private List<SourceCount> bySource;
    private List<DomainCount> topDomains;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Period {
        private Instant from;
        private Instant to;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DataCoverage {
        private Instant from;
        private Instant to;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SourceCount {
        private String sourceId;
        private long count;
        private long positive;
        private long negative;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DomainCount {
        private String domain;
        private long count;
    }
}