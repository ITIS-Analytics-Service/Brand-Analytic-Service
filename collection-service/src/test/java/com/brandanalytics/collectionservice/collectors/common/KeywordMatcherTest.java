package com.brandanalytics.collectionservice.collectors.common;

import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.models.MatchType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class KeywordMatcherTest {

    private final KeywordMatcher matcher = new KeywordMatcher();

    @ParameterizedTest
    @ValueSource(strings = {
            "Тинькофф представил новый продукт",
            "ТИНЬКОФФ повысил ставки",
            "Компания Тинькофф",
            "Тинькофф-банк",
            "Новости о «Тинькофф»"
    })
    void shouldMatchWord(String text) {
        List<Pattern> patterns = compile("Тинькофф", MatchType.WORD);

        assertThat(matcher.matches(null, text, patterns))
                .isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Тинькоффский продукт",
            "МойТинькофф",
            "Тинькофф123",
            "Сбербанк представил новый продукт"
    })
    void shouldNotMatchPartOfWord(String text) {
        List<Pattern> patterns = compile(
                "Тинькофф",
                MatchType.WORD
        );

        boolean result = matcher.matches(null, text, patterns);

        System.out.println("Text: " + text);
        System.out.println("Pattern: " + patterns.getFirst().pattern());
        System.out.println("Result: " + result);

        assertThat(matcher.matches(null, text, patterns))
                .isFalse();
    }

    @Test
    void shouldMatchPhraseWithMultipleSpace() {
        List<Pattern> patterns = compile(
                "Т банк",
                MatchType.PHRASE
        );

        boolean result = matcher.matches(
                "Т Банк представил новый продукт",
                null,
                patterns
        );

        assertThat(result).isTrue();
    }

    @Test
    void shouldNotMatchSeparatedPhrase() {
        List<Pattern> patterns = compile(
                "Т Банк",
                MatchType.PHRASE
        );

        boolean result = matcher.matches(
                "Т новый Банк",
                null,
                patterns
        );

        assertThat(result).isFalse();
    }

    @Test
    void shouldHandleSpecialCharacters() {
        List<Pattern> patterns = compile(
                "C++",
                MatchType.WORD
        );

        boolean result = matcher.matches(
                "Новая версия C++",
                null,
                patterns
        );

        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseWhenTitleAndTextAreNull() {
        List<Pattern> patterns = compile(
                "Тинькофф",
                MatchType.WORD
        );

        assertThat(matcher.matches(null, null, patterns))
                .isFalse();
    }

    private List<Pattern> compile(
            String value,
            MatchType matchType
    ) {
        return matcher.compile(
                List.of(new MonitoringKeywordRequest.KeywordItem(
                        value,
                        matchType
                ))
        );
    }

}