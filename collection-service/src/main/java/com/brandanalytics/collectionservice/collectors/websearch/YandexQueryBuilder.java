package com.brandanalytics.collectionservice.collectors.websearch;

import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.models.MatchType;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class YandexQueryBuilder {

    private static final int MAX_QUERY_LENGTH = 400;

    private static final int MAX_KEYWORD_WORDS = 37;

    private static final String OR_OPERATOR = " | ";

    private static final Pattern WORD_PATTERN =
            Pattern.compile("[\\p{L}\\p{N}]+");

    public List<String> build(CollectionRequest request) {
        List<String> queries = new ArrayList<>();
        List<String> currentGroup = new ArrayList<>();

        String dateFilter = buildDateFilter(request);

        int currentWordCount = 0;

        for (var keyword: request.keywords()) {
            String term = formatKeyword(keyword);

            int wordCount = (int) WORD_PATTERN
                    .matcher(term)
                    .results()
                    .count();

            if (wordCount == 0
                    || wordCount > MAX_KEYWORD_WORDS
                    || term.length() + dateFilter.length() + 2
                    > MAX_QUERY_LENGTH) {
                throw new IllegalArgumentException(
                        "Invalid or excessively long search keyword"
                );
            }

            currentGroup.add(term);
            String candidate = buildQuery(currentGroup, dateFilter);

            if (candidate.length() > MAX_QUERY_LENGTH
                    || currentWordCount + wordCount > MAX_KEYWORD_WORDS) {

                currentGroup.removeLast();

                queries.add(buildQuery(
                        currentGroup,
                        dateFilter
                ));

                currentGroup.clear();
                currentGroup.add(term);

                currentWordCount = 0;
            }

            currentWordCount += wordCount;
        }

        if (!currentGroup.isEmpty()) {
            queries.add(buildQuery(
                    currentGroup,
                    dateFilter
            ));
        }

        return List.copyOf(queries);
    }

    private String formatKeyword(
        MonitoringKeywordRequest.KeywordItem keywordItem
    ) {
        String value = keywordItem.value()
                .replaceAll("[\"|()*\\\\]", " ")
                .strip()
                .replaceAll("\\s+", " ");

        if (keywordItem.matchType() == MatchType.PHRASE
                || !value.matches("[\\p{L}\\p{N}_]+")) {
            return "\"" + value + "\"";
        }

        return value;
    }

    private String buildDateFilter(CollectionRequest request) {
        DateTimeFormatter formatter =
                DateTimeFormatter.BASIC_ISO_DATE;

        String since = request.since()
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .format(formatter);

        String until = request.until()
                .minusNanos(1)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .format(formatter);

        if (since.equals(until)) {
            return " date:" + since;
        }

        return " date:" + since + ".." + until;
    }

    private String buildQuery(
            List<String> keywords,
            String dateFilter
    ) {
        return "("
                + String.join(OR_OPERATOR, keywords)
                + ")"
                + dateFilter;
    }
}
