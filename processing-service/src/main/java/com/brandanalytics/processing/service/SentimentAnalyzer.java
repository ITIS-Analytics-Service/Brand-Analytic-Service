package com.brandanalytics.processing.service;

import com.brandanalytics.processing.dto.SentimentResult;
import com.brandanalytics.processing.entity.Sentiment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SentimentAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(SentimentAnalyzer.class);

    private final RestClient restClient;
    private final Set<String> positiveWords;
    private final Set<String> negativeWords;
    private final String modelVersion = "v1-lexicon-fallback";

    public SentimentAnalyzer(
            RestClient.Builder restClientBuilder,
            @Value("${ml.service.timeout-ms:5000}") int timeoutMs,
            @Value("${ml.service.url}") String mlServiceUrl,
            @Value("${sentiment.fallback.positive-words}") String positiveCsv,
            @Value("${sentiment.fallback.negative-words}") String negativeCsv) {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(timeoutMs);
        this.restClient = restClientBuilder.baseUrl(mlServiceUrl).requestFactory(factory).build();
        this.positiveWords = Arrays.stream(positiveCsv.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toUnmodifiableSet());
        this.negativeWords = Arrays.stream(negativeCsv.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Анализирует тональность текста. Пытается вызвать ML-сервис.
     * Если ML-сервис недоступен, использует внутренний словарный анализатор.
     */
    public SentimentResult analyze(String text) {
        if (text == null || text.isBlank()) {
            return new SentimentResult(Sentiment.NEUTRAL, null, modelVersion);
        }

        try {
            var request = new MlRequest(text);
            SentimentResult response = restClient.post()
                    .uri("/predict")
                    .body(request)
                    .retrieve()
                    .body(SentimentResult.class);
            if (response != null && response.getLabel() != null) {
                return response;
            }
        } catch (Exception e) {
            log.warn("ML Service unavailable, using fallback analyzer: {}", e.getMessage());
        }

        return fallbackAnalyze(text);
    }

    /**
     * Простой словарный анализатор на основе подсчёта позитивных/негативных слов.
     */
    private SentimentResult fallbackAnalyze(String text) {
        Set<String> words = new java.util.HashSet<>(Arrays.asList(
                text.toLowerCase(java.util.Locale.ROOT).split("[^\\p{L}\\p{N}]+")));
        long positiveCount = positiveWords.stream().filter(words::contains).count();
        long negativeCount = negativeWords.stream().filter(words::contains).count();

        Sentiment label;
        float score;

        if (positiveCount > negativeCount) {
            label = Sentiment.POSITIVE;
            score = (float) positiveCount / (positiveCount + negativeCount + 1);
        } else if (negativeCount > positiveCount) {
            label = Sentiment.NEGATIVE;
            score = (float) negativeCount / (positiveCount + negativeCount + 1);
        } else {
            label = Sentiment.NEUTRAL;
            score = 0.5f;
        }
        return new SentimentResult(label, score, modelVersion);
    }

    private record MlRequest(String text) {}
}
