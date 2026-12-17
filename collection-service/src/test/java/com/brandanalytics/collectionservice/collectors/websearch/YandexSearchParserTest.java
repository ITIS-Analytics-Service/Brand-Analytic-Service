package com.brandanalytics.collectionservice.collectors.websearch;


import com.brandanalytics.collectionservice.dto.websearch.WebSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YandexSearchParserTest {

    private YandexSearchParser parser;

    @BeforeEach
    void setUp() {
        parser = new YandexSearchParser();
    }

    @Test
    void shouldParseYandexSearchResults() throws IOException {
        String html = loadHtml();

        List<WebSearchResult> results = parser.parse(html);

        assertThat(results).hasSize(12);

        assertThat(results).allSatisfy(result -> {
            assertThat(result.url()).isNotBlank();
            assertThat(result.title()).isNotBlank();
            assertThat(result.snippet()).isNotBlank();
        });
    }

    @Test
    void shouldExtractPublicationCorrectly() throws Exception {
        String html = loadHtml();

        List<WebSearchResult> results = parser.parse(html);

        assertThat(results)
                .filteredOn(result -> result.url().equals(
                        "https://www.kommersant.ru/doc/6747919"
                ))
                .singleElement()
                .satisfies(result -> {
                    assertThat(result.title())
                            .contains("Тинькофф");

                    assertThat(result.snippet())
                            .contains("системообразующим");

                    assertThat(result.title())
                            .doesNotContain("<b>", "</b>");
                });
    }

    void shouldReturnEmptyListWhenNoResultsFound() {
        String html = """
                <html>
                    <body>
                        <div>Ничего не найдено</div>
                    </body>
                </html>
                """;

        List<WebSearchResult> results = parser.parse(html);

        assertThat(results).isEmpty();
    }

    private String loadHtml() throws IOException {
        ClassPathResource resource = new ClassPathResource(
                "search-response.html"
        );

        return resource.getContentAsString(StandardCharsets.UTF_8);
    }
}