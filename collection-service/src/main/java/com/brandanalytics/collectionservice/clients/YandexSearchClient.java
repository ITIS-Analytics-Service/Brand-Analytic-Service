package com.brandanalytics.collectionservice.clients;

import com.brandanalytics.collectionservice.dto.websearch.YandexSearchRequest;
import com.brandanalytics.collectionservice.dto.websearch.YandexSearchResponse;
import com.brandanalytics.collectionservice.properties.YandexSearchProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
public class YandexSearchClient {

    private final RestClient yandexRestClient;
    private final YandexSearchProperties properties;

    public YandexSearchClient(
            @Qualifier("yandexRestClient") RestClient yandexRestClient,
            YandexSearchProperties properties
    ) {
        this.yandexRestClient = yandexRestClient;
        this.properties = properties;
    }

    public String search(String queryText) {
        if (queryText == null || queryText.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }

        YandexSearchRequest request = new YandexSearchRequest(
                new YandexSearchRequest.Query(
                        properties.searchType(),
                        queryText,
                        "FAMILY_MODE_STRICT",
                        "0",
                        "FIX_TYPO_MODE_OFF"
                ),
                new YandexSearchRequest.GroupSpec(
                        String.valueOf(properties.groupsOnPage())
                ),
                properties.region(),
                "LOCALIZATION_RU",
                properties.folderId(),
                "FORMAT_HTML"
        );

        YandexSearchResponse response = yandexRestClient
                .post()
                .uri("/v2/web/search")
                .header("Authorization", "Api-Key " + properties.apiKey())
                .body(request)
                .retrieve()
                .body(YandexSearchResponse.class);

        if (response == null || response.rawData() == null) {
            throw new IllegalStateException(
                    "Yandex Search API returned an empty response"
            );
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(response.rawData());
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "Failed to decode Yandex Search API response", e
            );
        }
    }
}
