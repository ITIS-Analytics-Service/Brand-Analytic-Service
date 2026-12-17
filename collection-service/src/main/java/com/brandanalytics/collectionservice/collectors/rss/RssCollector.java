package com.brandanalytics.collectionservice.collectors.rss;

import com.brandanalytics.collectionservice.clients.RssClient;
import com.brandanalytics.collectionservice.collectors.Collector;
import com.brandanalytics.collectionservice.collectors.RawMentionConsumer;
import com.brandanalytics.collectionservice.collectors.common.ExclusionFilter;
import com.brandanalytics.collectionservice.collectors.common.KeywordMatcher;
import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.dto.rss.RssPublication;
import com.brandanalytics.collectionservice.messaging.events.RawMention;
import com.brandanalytics.collectionservice.properties.RssProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class RssCollector implements Collector {

    private final RssClient rssClient;
    private final RssProperties properties;
    private final KeywordMatcher keywordMatcher;
    private final ExclusionFilter exclusionFilter;

    @Override
    public String sourceCode() {
        return "rss";
    }

    @Override
    public int collect(UUID jobId, UUID brandId, CollectionRequest request, RawMentionConsumer consumer) {
        List<RssProperties.Feed> feeds = properties.feeds();

        if (feeds == null || feeds.isEmpty()) {
            throw new IllegalStateException(
                    "No RSS feeds configured"
            );
        }

        List<Pattern> patterns = keywordMatcher.compile(request.keywords());

        Set<String> processedUrls = new HashSet<>();
        int collectedCount = 0;
        int successfulFeeds = 0;
        log.info(
                "Starting RSS collection for job {}. Feeds: {}",
                jobId,
                feeds.size()
        );

        for (RssProperties.Feed feed : feeds) {
            List<RssPublication> publications;
            try {
                publications = rssClient.fetch(feed.url());

                successfulFeeds++;
            } catch (RestClientException | IllegalStateException e) {
                log.warn(
                        "Failed to fetch RSS feed {} for job {}: {}",
                        feed.name(),
                        jobId,
                        e.getMessage()
                );

                continue;
            }

            for (RssPublication publication: publications) {
                if (!request.containsPublicationTime(
                        publication.publishedAt()
                )) {
                    continue;
                }

                if (exclusionFilter.isExcluded(
                        publication.url(),
                        request.exclusions()
                )) {
                    continue;
                }

                if (!keywordMatcher.matches(
                        publication.title(),
                        publication.text(),
                        patterns
                )) {
                    continue;
                }

                if (!processedUrls.add(publication.url())) {
                    continue;
                }

                RawMention mention = toRawMention(
                        publication,
                        jobId,
                        brandId
                );

                consumer.accept(mention);

                collectedCount++;
            }
        }

        if(successfulFeeds == 0) {
            throw new IllegalStateException(
                    "All RSS feeds failed"
            );
        }
        log.info(
                "RSS collection completed for job {}. " +
                        "Successful feeds: {}/{}. Mentions: {}",
                jobId,
                successfulFeeds,
                feeds.size(),
                collectedCount
        );

        return collectedCount;
    }

    private RawMention toRawMention(
            RssPublication publication,
            UUID jobId,
            UUID brandId
    ) {
        return new RawMention(
                UUID.randomUUID(),
                jobId,
                brandId,
                sourceCode(),
                publication.externalId(),
                publication.url(),
                publication.title(),
                publication.text(),
                publication.author(),
                publication.publishedAt(),
                Instant.now()
        );
    }
}
