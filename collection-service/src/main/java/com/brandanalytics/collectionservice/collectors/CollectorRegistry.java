package com.brandanalytics.collectionservice.collectors;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class CollectorRegistry {

    private final Map<String, Collector> collectors;

    public CollectorRegistry(List<Collector> collectorList) {
        Map<String, Collector> collectorMap = new HashMap<>();

        for (Collector collector: collectorList) {
            String sourceCode = collector.sourceCode();

            if (sourceCode == null || sourceCode.isBlank()) {
                throw new IllegalStateException(
                        "Collector sourceCode must not be null or blank"
                );
            }

            Collector existing = collectorMap.putIfAbsent(
                    sourceCode,
                    collector
            );

            if (existing != null) {
                throw new IllegalStateException(
                        "Multiple collectors registered for source: " + sourceCode
                );
            }

        }
        this.collectors = Map.copyOf(collectorMap);
    }

    public Optional<Collector> find(String sourceCode) {
        return Optional.ofNullable(collectors.get(sourceCode));
    }
}
