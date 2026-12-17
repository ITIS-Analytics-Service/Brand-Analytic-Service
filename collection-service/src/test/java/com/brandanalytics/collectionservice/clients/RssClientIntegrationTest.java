package com.brandanalytics.collectionservice.clients;

import com.brandanalytics.collectionservice.config.RssConfig;
import com.brandanalytics.collectionservice.dto.rss.RssPublication;
import com.brandanalytics.collectionservice.properties.RssProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@Tag("integration")
class RssClientIntegrationTest {

    private RssClient rssClient;

    @BeforeEach
    void setUp() {
        RssProperties properties = new RssProperties(
                Duration.ofSeconds(5),
                Duration.ofSeconds(15),
                List.of()
        );

        RssConfig config = new RssConfig();

        RestClient restClient = config.rssRestClient(
                RestClient.builder(),
                properties
        );

        rssClient = new RssClient(restClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://lenta.ru/rss/news",
            "https://www.interfax.ru/rss.asp",
            "https://www.vedomosti.ru/rss/news"
    })
    void shouldFetchRealRssFeed(String url) {
        List<RssPublication> publications =
                rssClient.fetch(URI.create(url));

        assertThat(publications).isNotEmpty();

        assertThat(publications).allSatisfy(
                publication -> assertThat(publication.url()).isNotBlank()
        );

        long publicationsWithDate = publications.stream()
                .filter(p -> p.publishedAt() != null)
                .count();

        long publicationsWithText = publications.stream()
                .filter(p -> p.text() != null && !p.text().isBlank())
                .count();

        System.out.println("================================");
        System.out.println("RSS: " + url);
        System.out.println("Total: " + publications.size());
        System.out.println("With date: " + publicationsWithDate);
        System.out.println("With text: " + publicationsWithText);

        publications.stream()
                .limit(3)
                .forEach(publication -> {
                    System.out.println("------------------------");
                    System.out.println("Title: " + publication.title());
                    System.out.println("URL: " + publication.url());
                    System.out.println("Author: " + publication.author());
                    System.out.println("Date: " + publication.publishedAt());
                    System.out.println("Text: " + publication.text());
                });

        assertThat(publicationsWithDate).isPositive();
    }

}