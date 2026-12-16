package com.brandanalytics.processing.controller;

import com.brandanalytics.processing.dto.AnalyticsOverviewResponse;
import com.brandanalytics.processing.dto.TimeseriesResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import com.brandanalytics.processing.repository.MentionRepository;

import java.time.*;
import java.util.List;

@RestController
@RequestMapping("/analytics")
public class AnalyticsController {

    private final MentionRepository mentionRepository;

    public AnalyticsController(MentionRepository mentionRepository) {
        this.mentionRepository = mentionRepository;
    }

    @GetMapping("/overview")
    public AnalyticsOverviewResponse overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        Instant now = Instant.now();
        Instant defaultFrom = now.minus(Duration.ofDays(7));
        Instant fromResolved = from != null ? from : defaultFrom;
        Instant toResolved = to != null ? to : now;

        // Ограничение: не более 90 дней
        if (Duration.between(fromResolved, toResolved).toDays() > 90) {
            throw new IllegalArgumentException("Period cannot exceed 90 days");
        }

        long total = mentionRepository.countByBrandIdAndPublishedAtBetween(null, fromResolved, toResolved);
        long withoutDate = mentionRepository.countMentionsWithoutDate(null);

        // Упрощённые агрегаты (в реальном проекте — отдельные запросы)
        return new AnalyticsOverviewResponse(
                new AnalyticsOverviewResponse.Period(fromResolved, toResolved),
                new AnalyticsOverviewResponse.DataCoverage(fromResolved, toResolved),
                total,
                withoutDate,
                java.util.Map.of("POSITIVE", 0L, "NEGATIVE", 0L, "NEUTRAL", 0L, "MIXED", 0L),
                List.of(),
                List.of()
        );
    }

    @GetMapping("/timeseries")
    public TimeseriesResponse timeseries(
            @RequestParam(defaultValue = "day") String interval,
            @RequestParam(defaultValue = "publishedAt") String groupBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        Instant now = Instant.now();
        Instant defaultFrom = now.minus(Duration.ofDays(30));
        Instant fromResolved = from != null ? from : defaultFrom;
        Instant toResolved = to != null ? to : now;

        if (Duration.between(fromResolved, toResolved).toDays() > 90) {
            throw new IllegalArgumentException("Period cannot exceed 90 days");
        }

        LocalDate fromDate = fromResolved.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate toDate = toResolved.atZone(ZoneOffset.UTC).toLocalDate();

        return new TimeseriesResponse(
                interval,
                groupBy,
                new TimeseriesResponse.Coverage(fromDate, toDate),
                List.of()
        );
    }
}
