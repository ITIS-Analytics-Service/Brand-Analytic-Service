package com.brandanalytics.collectionservice.collectors.common;

import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class KeywordMatcher {

    private static final int FLAGS =
            Pattern.CASE_INSENSITIVE
            | Pattern.UNICODE_CASE
            | Pattern.UNICODE_CHARACTER_CLASS;

    private static final String LEFT_BOUNDARY =
            "(?<![\\\\p{L}\\\\p{N}_])";

    private static final String RIGHT_BOUNDARY =
            "(?![\\\\p{L}\\\\p{N}_])";


    public List<Pattern> compile(
            List<MonitoringKeywordRequest.KeywordItem> keywords
    ) {
        return keywords.stream()
                .map(this::compileKeyword)
                .toList();
    }

    public boolean matches(
            String title,
            String text,
            List<Pattern> patterns
    ) {
        for (Pattern pattern: patterns) {
            if (containsMatch(title, pattern)
                    || containsMatch(text, pattern)) {
                return true;
            }
        }

        return false;
    }

    private boolean containsMatch(
            String text,
            Pattern pattern
    ) {
        return text != null
                && !text.isBlank()
                && pattern.matcher(text).find();
    }

    private Pattern compileKeyword(
            MonitoringKeywordRequest.KeywordItem keyword
    ) {
        String value = keyword.value().strip();

        String expression = switch (keyword.matchType()) {
            case WORD -> Pattern.quote(value);

            case PHRASE -> Pattern.compile("\\s+", FLAGS)
                    .splitAsStream(value)
                    .map(Pattern::quote)
                    .collect(Collectors.joining("\\s+"));
        };

        return Pattern.compile(
                LEFT_BOUNDARY + expression + RIGHT_BOUNDARY,
                FLAGS
        );
    }
}
