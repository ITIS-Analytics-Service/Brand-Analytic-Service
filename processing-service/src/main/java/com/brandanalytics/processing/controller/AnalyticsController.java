package com.brandanalytics.processing.controller;

import com.brandanalytics.processing.dto.AnalyticsOverviewResponse;
import com.brandanalytics.processing.dto.AnalyticsOverviewResponse.*;
import com.brandanalytics.processing.dto.TimeseriesResponse;
import com.brandanalytics.processing.entity.Sentiment;
import com.brandanalytics.processing.repository.MentionRepository;
import com.brandanalytics.processing.repository.MentionRepository.AnalyticsRow;
import com.brandanalytics.processing.service.BrandResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final MentionRepository mentions;
    private final BrandResolver brands;

    @GetMapping("/overview")
    public AnalyticsOverviewResponse overview(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        var period = range(from, to, 7);
        var rows = mentions.analytics(brands.resolve(jwt), period.getFrom(), period.getTo());
        var times = rows.stream().map(AnalyticsController::effective).sorted().toList();
        var coverage = times.isEmpty() ? new DataCoverage(null, null)
                : new DataCoverage(times.getFirst(), times.getLast());
        Map<String, Long> totals = new LinkedHashMap<>();
        for (var label : Sentiment.values()) {
            totals.put(label.name(), count(rows, label));
        }
        var sources = rows.stream().collect(Collectors.groupingBy(AnalyticsRow::getSourceId))
                .entrySet().stream().map(entry -> {
                    var items = entry.getValue();
                    return new SourceCount(entry.getKey(), items.size(),
                            count(items, Sentiment.POSITIVE), count(items, Sentiment.NEGATIVE));
                }).sorted(Comparator.comparingLong(SourceCount::getCount).reversed()).toList();
        var domains = rows.stream().map(row -> domain(row.getUrl())).filter(Objects::nonNull)
                .collect(Collectors.groupingBy(d -> d, Collectors.counting()))
                .entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10).map(e -> new DomainCount(e.getKey(), e.getValue())).toList();
        long missing = rows.stream().filter(r -> r.getPublishedAt() == null).count();
        return new AnalyticsOverviewResponse(period, coverage, rows.size(), missing,
                totals, sources, domains);
    }

    @GetMapping("/timeseries")
    public TimeseriesResponse timeseries(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "day") String interval,
            @RequestParam(defaultValue = "publishedAt") String groupBy,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        if (!"day".equals(interval) || !Set.of("publishedAt", "collectedAt").contains(groupBy)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected day and publishedAt or collectedAt");
        }
        var period = range(from, to, 30);
        UUID brand = brands.resolve(jwt);
        boolean collected = groupBy.equals("collectedAt");
        var rows = collected
                ? mentions.findByBrandIdAndCollectedAtGreaterThanEqualAndCollectedAtLessThan(
                        brand, period.getFrom(), period.getTo())
                : mentions.analytics(brand, period.getFrom(), period.getTo());
        var days = rows.stream().collect(Collectors.groupingBy(
                row -> day(collected ? row.getCollectedAt() : effective(row))));
        LocalDate start = day(period.getFrom());
        LocalDate last = day(period.getTo().minusNanos(1));
        var points = start.datesUntil(last.plusDays(1)).map(date -> {
            var items = days.getOrDefault(date, List.of());
            return new TimeseriesResponse.Point(date, items.size(), count(items, Sentiment.POSITIVE),
                    count(items, Sentiment.NEGATIVE), count(items, Sentiment.NEUTRAL), 0);
        }).toList();
        return new TimeseriesResponse(interval, groupBy,
                new TimeseriesResponse.Coverage(start, last), points);
    }

    private static AnalyticsOverviewResponse.Period range(Instant from, Instant to, int days) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(Duration.ofDays(days)) : from;
        if (!start.isBefore(end) || Duration.between(start, end).compareTo(Duration.ofDays(90)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid period");
        }
        return new AnalyticsOverviewResponse.Period(start, end);
    }

    private static LocalDate day(Instant time) {
        return time.atZone(ZoneOffset.UTC).toLocalDate();
    }

    private static Instant effective(AnalyticsRow row) {
        return row.getPublishedAt() == null ? row.getCollectedAt() : row.getPublishedAt();
    }

    private static long count(List<AnalyticsRow> rows, Sentiment label) {
        return rows.stream().filter(r -> r.getSentiment() == label).count();
    }

    private static String domain(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
