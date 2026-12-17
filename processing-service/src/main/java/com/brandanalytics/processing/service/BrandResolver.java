package com.brandanalytics.processing.service;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BrandResolver {
    private final RestClient collection;

    public BrandResolver(RestClient.Builder builder, @Value("${app.collection-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        collection = builder.baseUrl(url).requestFactory(factory).build();
    }

    public UUID resolve(Jwt jwt) {
        try {
            Brand config = collection.get().uri("/brands/me")
                    .headers(h -> h.setBearerAuth(jwt.getTokenValue()))
                    .retrieve().body(Brand.class);
            if (config != null && config.brandId() != null) {
                return config.brandId();
            }
        } catch (HttpClientErrorException ex) {
            switch (ex.getStatusCode().value()) {
                case 401, 403, 404 -> throw new ResponseStatusException(ex.getStatusCode());
                default -> throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
            }
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record Brand(UUID brandId) {}
}
