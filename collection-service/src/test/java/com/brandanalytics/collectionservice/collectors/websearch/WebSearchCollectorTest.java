package com.brandanalytics.collectionservice.collectors.websearch;

import com.brandanalytics.collectionservice.clients.YandexSearchClient;
import com.brandanalytics.collectionservice.collectors.common.ExclusionFilter;
import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.messaging.events.RawMention;
import com.brandanalytics.collectionservice.models.ExclusionType;
import com.brandanalytics.collectionservice.models.MatchType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebSearchCollectorTest {

    @Mock
    private YandexSearchClient yandexSearchClient;

    private WebSearchCollector collector;

    private UUID jobId;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        jobId = UUID.randomUUID();
        brandId = UUID.randomUUID();

        collector = new WebSearchCollector(
                yandexSearchClient,
                new YandexSearchParser(),
                new YandexQueryBuilder(),
                new ExclusionFilter()
        );
    }

    @Test
    void shouldCollectRawMentions() throws IOException {
        // Arrange
        CollectionRequest request = createRequest(List.of());

        List<RawMention> mentions = new ArrayList<>();

        when(yandexSearchClient.search(anyString()))
                .thenReturn(loadHtml());

        int collectedCount = collector.collect(
                jobId,
                brandId,
                request,
                mentions::add
        );

        assertThat(collectedCount).isEqualTo(12);

        assertThat(mentions).hasSize(collectedCount);

        assertThat(mentions).allSatisfy(mention -> {
            assertThat(mention.eventId()).isNotNull();
            assertThat(mention.jobId()).isEqualTo(jobId);
            assertThat(mention.brandId()).isEqualTo(brandId);
            assertThat(mention.sourceId()).isEqualTo("web_search");
            assertThat(mention.url()).isNotBlank();
            assertThat(mention.title()).isNotBlank();
            assertThat(mention.collectedAt()).isNotNull();
        });

        verify(yandexSearchClient, times(1))
                .search(anyString());
    }

    @Test
    void shouldExcludeSpecifiedDomain() throws IOException {
        CollectionRequest request = createRequest(
                List.of(
                        new ExclusionRequest(
                                ExclusionType.DOMAIN,
                                "tbank.ru"
                        )
                )
        );

        List<RawMention> mentions = new ArrayList<>();

        when(yandexSearchClient.search(anyString()))
                .thenReturn(loadHtml());

        int collectedCount = collector.collect(
                jobId,
                brandId,
                request,
                mentions::add
        );

        assertThat(collectedCount).isEqualTo(mentions.size());

        assertThat(mentions).isNotEmpty();

        assertThat(mentions)
                .extracting(RawMention::url)
                .doesNotContain(
                        "https://www.tbank.ru/",
                        "https://www.tbank.ru/about/"
                );
    }

    @Test
    void shouldReturnZeroWhenNoMentionsFound() {
        CollectionRequest request = createRequest(List.of());

        List<RawMention> mentions = new ArrayList<>();

        when(yandexSearchClient.search(anyString()))
                .thenReturn("<html><body></body></html>");

        int collectedCount = collector.collect(
                jobId,
                brandId,
                request,
                mentions::add
        );

        assertThat(collectedCount).isZero();
        assertThat(mentions).isEmpty();
    }

    private CollectionRequest createRequest(
            List<ExclusionRequest> exclusions
    ) {
        return new CollectionRequest(
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-16T00:00:00Z"),
                List.of(
                        new MonitoringKeywordRequest.KeywordItem(
                                "Тинькофф",
                                MatchType.WORD
                        ),
                        new MonitoringKeywordRequest.KeywordItem(
                                "Т-Банк",
                                MatchType.WORD
                        ),
                        new MonitoringKeywordRequest.KeywordItem(
                                "Тинькофф Банк",
                                MatchType.PHRASE
                        )
                ),
                exclusions
        );
    }

    private String loadHtml() throws IOException {
        return new ClassPathResource(
                "search-response.html"
        ).getContentAsString(StandardCharsets.UTF_8);
    }
}