package com.brandanalytics.collectionservice.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "app.rss")
public record RssProperties(
        Duration connectTimeout,
        Duration readTimeout,
        List<Feed> feeds
) {

    public record Feed(
            String name,
            URI url
    ) {}
}
