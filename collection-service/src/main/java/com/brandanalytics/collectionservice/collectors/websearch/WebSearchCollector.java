package com.brandanalytics.collectionservice.collectors.websearch;

import com.brandanalytics.collectionservice.clients.YandexSearchClient;
import com.brandanalytics.collectionservice.collectors.Collector;
import com.brandanalytics.collectionservice.collectors.RawMentionConsumer;
import com.brandanalytics.collectionservice.collectors.common.ExclusionFilter;
import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.messaging.events.RawMention;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
public class WebSearchCollector implements Collector {

    private final YandexSearchClient yandexSearchClient;
    private final YandexSearchParser yandexSearchParser;
    private final YandexQueryBuilder queryBuilder;
    private final ExclusionFilter exclusionFilter;

    public WebSearchCollector(YandexSearchClient yandexSearchClient, YandexSearchParser yandexSearchParser, YandexQueryBuilder queryBuilder, ExclusionFilter exclusionFilter) {
        this.yandexSearchClient = yandexSearchClient;
        this.yandexSearchParser = yandexSearchParser;
        this.queryBuilder = queryBuilder;
        this.exclusionFilter = exclusionFilter;
    }

    @Override
    public String sourceCode() {
        return "web_search";
    }

    @Override
    public int collect(
            UUID jobId,
            UUID brandId,
            CollectionRequest request,
            RawMentionConsumer consumer
    ) {
        List<String> queries = queryBuilder.build(request);

        Set<String> processedUrls = new HashSet<>();

        int collectedCount = 0;

        log.info(
                "Starting web search for job {}. Queries: {}",
                jobId,
                queries.size()
        );

        for (String query : queries) {
            String html = yandexSearchClient.search(query);
            var results = yandexSearchParser.parse(html);

            for (var result : results) {
                if (exclusionFilter.isExcluded(
                        result.url(),
                        request.exclusions()
                )) {
                    continue;
                }

                if (!processedUrls.add(result.url())) {
                    continue;
                }

                RawMention mention = new RawMention(
                        UUID.randomUUID(),
                        jobId,
                        brandId,
                        sourceCode(),
                        null,
                        result.url(),
                        result.title(),
                        result.snippet(),
                        null,
                        null,
                        Instant.now()
                );

                consumer.accept(mention);
                collectedCount++;
            }
        }

        log.info(
                "Web search completed for job {}. Mentions found: {}",
                jobId,
                collectedCount
        );

        return collectedCount;
    }
}
