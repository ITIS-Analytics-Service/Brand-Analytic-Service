package com.brandanalytics.collectionservice.collectors.rss;

import com.brandanalytics.collectionservice.clients.RssClient;
import com.brandanalytics.collectionservice.collectors.common.ExclusionFilter;
import com.brandanalytics.collectionservice.collectors.common.KeywordMatcher;
import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.dto.rss.RssPublication;
import com.brandanalytics.collectionservice.messaging.events.RawMention;
import com.brandanalytics.collectionservice.models.ExclusionType;
import com.brandanalytics.collectionservice.models.MatchType;
import com.brandanalytics.collectionservice.properties.RssProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RssCollectorTest {

    @Mock
    private RssClient rssClient;

    private RssCollector collector;

    private UUID jobId;
    private UUID brandId;

    private static final URI FIRST_FEED =
            URI.create("https://first.ru/rss");

    private static final URI SECOND_FEED =
            URI.create("https://second.ru/rss");

    private static final Instant SINCE =
            Instant.parse("2026-12-01T00:00:00Z");

    private static final Instant UNTIL =
            Instant.parse("2026-12-16T00:00:00Z");

    private static final Instant PUBLISHED_AT =
            Instant.parse("2026-12-10T12:00:00Z");

    @BeforeEach
    void setUp() {
        jobId = UUID.randomUUID();
        brandId = UUID.randomUUID();

        RssProperties properties = new RssProperties(
                Duration.ofSeconds(5),
                Duration.ofSeconds(15),
                List.of(
                        new RssProperties.Feed("First", FIRST_FEED),
                        new RssProperties.Feed("Second", SECOND_FEED)
                )
        );

        collector = new RssCollector(
                rssClient,
                properties,
                new KeywordMatcher(),
                new ExclusionFilter()
        );
    }

    @Test
    void shouldCollectionOnlyRelevantPublications() {
        when(rssClient.fetch(FIRST_FEED))
                .thenReturn(List.of(
                        publication(
                                "https://first.ru/1",
                                "Тинькофф представил новый продукт",
                                PUBLISHED_AT
                        ),
                        publication(
                                "https://first.ru/2",
                                "Сбербанк повысил ставки",
                                PUBLISHED_AT
                        ),
                        publication(
                                "https://first.ru/3",
                                "Тинькофф запустил сервис",
                                SINCE.minusSeconds(1)
                        ),
                        publication(
                                "https://first.ru/4",
                                "Новости Тинькофф",
                                null
                        )
                ));

        when(rssClient.fetch(SECOND_FEED))
                .thenReturn(List.of());

        List<RawMention> mentions = new ArrayList<>();

        int count = collector.collect(
                jobId,
                brandId,
                createRequest(List.of()),
                mentions::add
        );

        assertThat(count).isEqualTo(1);

        assertThat(mentions).singleElement()
                .satisfies(mention -> {
                    assertThat(mention.url())
                            .isEqualTo("https://first.ru/1");

                    assertThat(mention.sourceId())
                            .isEqualTo("rss");

                    assertThat(mention.jobId()).isEqualTo(jobId);
                    assertThat(mention.brandId()).isEqualTo(brandId);
                    assertThat(mention.publishedAt()).isEqualTo(PUBLISHED_AT);
                    assertThat(mention.eventId()).isNotNull();
                    assertThat(mention.collectedAt()).isNotNull();
                });
    }

    @Test
    void shouldRemoveDuplicatePublications() {
        RssPublication publication = publication(
                "https://first.ru/1",
                "Тинькофф представил новый продукт",
                PUBLISHED_AT
        );

        when(rssClient.fetch(FIRST_FEED))
                .thenReturn(List.of(publication));

        when(rssClient.fetch(SECOND_FEED))
                .thenReturn(List.of(publication));

        List<RawMention> mentions = new ArrayList<>();

        int count = collector.collect(
                jobId,
                brandId,
                createRequest(List.of()),
                mentions::add
        );

        assertThat(count).isEqualTo(1);
        assertThat(mentions).hasSize(1);
    }

    @Test
    void shouldExcludeSpecifiedDomain() {
        when(rssClient.fetch(FIRST_FEED))
                .thenReturn(List.of(
                        publication(
                                "https://www.tbank.ru/news/1",
                                "Новости Тинькофф",
                                PUBLISHED_AT
                        )
                ));

        when(rssClient.fetch(SECOND_FEED))
                .thenReturn(List.of());

        CollectionRequest request = createRequest(
                List.of(
                        new ExclusionRequest(
                                ExclusionType.DOMAIN,
                                "tbank.ru"
                        )
                )
        );

        List<RawMention> mentions = new ArrayList<>();

        int count = collector.collect(
                jobId,
                brandId,
                request,
                mentions::add
        );

        assertThat(count).isZero();
        assertThat(mentions).isEmpty();
    }

    @Test
    void shouldContinueWhenOneFeedFails() {
        when(rssClient.fetch(FIRST_FEED))
                .thenThrow(new RestClientException(
                        "Service unavailable"
                ));

        when(rssClient.fetch(SECOND_FEED))
                .thenReturn(List.of(
                        publication(
                                "https://second.ru/1",
                                "Тинькофф представил новый продукт",
                                PUBLISHED_AT
                        )
                ));

        List<RawMention> mentions = new ArrayList<>();

        int count = collector.collect(
                jobId,
                brandId,
                createRequest(List.of()),
                mentions::add
        );

        assertThat(count).isEqualTo(1);
        assertThat(mentions).hasSize(1);

        verify(rssClient).fetch(FIRST_FEED);
        verify(rssClient).fetch(SECOND_FEED);
    }

    @Test
    void shouldFailWhenAllFeedsAreUnavailable() {
        when(rssClient.fetch(any(URI.class)))
                .thenThrow(new RestClientException(
                        "Service unavailable"
                ));

        assertThatThrownBy(() -> collector.collect(
                jobId,
                brandId,
                createRequest(List.of()),
                mention -> {}
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("All RSS feeds failed");

        verify(rssClient, times(2))
                .fetch(any(URI.class));
    }

    @Test
    void shouldPropagateConsumerException() {
        when(rssClient.fetch(FIRST_FEED))
                .thenReturn(List.of(
                        publication(
                                "https://first.ru/1",
                                "Новости Тинькофф",
                                PUBLISHED_AT
                        )
                ));

        assertThatThrownBy(() -> collector.collect(
                jobId,
                brandId,
                createRequest(List.of()),
                mention -> {
                    throw new IllegalStateException(
                            "Kafka unavailable"
                    );
                }
        ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Kafka unavailable");
    }


    private CollectionRequest createRequest(
            List<ExclusionRequest> exclusions
    ) {
        return new CollectionRequest(
                SINCE,
                UNTIL,
                List.of(
                        new MonitoringKeywordRequest.KeywordItem(
                                "Тинькофф",
                                MatchType.WORD
                        )
                ),
                exclusions
        );
    }

    private RssPublication publication(
            String url,
            String title,
            Instant publishedAt
    ) {
        return new RssPublication(
                UUID.randomUUID().toString(),
                url,
                title,
                "Описание публикации",
                "Автор",
                publishedAt
        );
    }

}