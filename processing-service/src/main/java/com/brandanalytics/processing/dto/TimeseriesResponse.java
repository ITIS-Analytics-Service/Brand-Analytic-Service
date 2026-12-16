package com.brandanalytics.processing.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TimeseriesResponse {

    private String interval;
    private String groupBy;
    private Coverage dataCoverage;
    private List<Point> points;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Coverage {
        private LocalDate from;
        private LocalDate to;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Point {
        private LocalDate date;
        private long total;
        private long positive;
        private long negative;
        private long neutral;
        private long mixed;
    }
}
