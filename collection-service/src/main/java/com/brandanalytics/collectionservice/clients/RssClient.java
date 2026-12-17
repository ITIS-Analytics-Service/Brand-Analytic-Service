package com.brandanalytics.collectionservice.clients;

import com.brandanalytics.collectionservice.dto.rss.RssPublication;
import com.rometools.rome.feed.synd.SyndContent;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
public class RssClient {

    private final RestClient rssRestClient;

    public RssClient(
            @Qualifier("rssRestClient")
            RestClient rssRestClient
    ) {
        this.rssRestClient = rssRestClient;
    }

    public List<RssPublication> fetch(URI url) {
        log.debug("Fetching RSS feed: {}", url);

        byte[] response = rssRestClient
                .get()
                .uri(url)
                .retrieve()
                .body(byte[].class);

        if (response == null || response.length == 0) {
            throw new IllegalStateException(
                    "RSS feed returned an empty response: " + url
            );
        }

        try(XmlReader reader = new XmlReader(
                new ByteArrayInputStream(response)
        )) {
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(reader);

            List<RssPublication> publications = feed.getEntries()
                    .stream()
                    .filter(entry -> entry.getLink() != null
                            && !entry.getLink().isBlank())
                    .map(this::toPublication)
                    .toList();

            log.debug(
                    "Fetched {} publications from {}",
                    publications.size(),
                    url
            );

            return publications;
        } catch (IOException | FeedException e) {
            throw new IllegalStateException(
                    "Failed to parse RSS feed: " + url,
                    e
            );
        }
    }

    private RssPublication toPublication(SyndEntry entry) {
        Instant publishedAt = entry.getPublishedDate() == null
                ? null
                : entry.getPublishedDate().toInstant();

        return new RssPublication(
                entry.getUri(),
                entry.getLink().strip(),
                cleanHtml(entry.getTitle()),
                extractText(entry),
                entry.getAuthor(),
                publishedAt

        );
    }

    private String extractText(SyndEntry entry) {
        for (SyndContent content : entry.getContents()) {
            String text = cleanHtml(content.getValue());

            if (text != null && !text.isBlank()) {
                return text;
            }
        }

        if (entry.getDescription() != null) {
            return cleanHtml(entry.getDescription().getValue());
        }

        return null;
    }

    private String cleanHtml(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return Jsoup.parse(value).text();
    }
}
