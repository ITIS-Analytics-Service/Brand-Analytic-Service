package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringKeywordResponse;
import com.brandanalytics.collectionservice.exceptions.KeywordsDuplicateException;
import com.brandanalytics.collectionservice.exceptions.UserConfigNotFoundException;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringKeyword;
import com.brandanalytics.collectionservice.repositories.MonitoringKeywordRepository;
import com.brandanalytics.collectionservice.repositories.MonitoringConfigRepository;
import com.brandanalytics.collectionservice.services.MonitoringKeywordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
public class MonitoringKeywordServiceImpl implements MonitoringKeywordService {

    private final MonitoringConfigRepository configRepository;

    private final MonitoringKeywordRepository keywordRepository;

    public MonitoringKeywordServiceImpl(MonitoringConfigRepository configRepository, MonitoringKeywordRepository keywordRepository) {
        this.configRepository = configRepository;
        this.keywordRepository = keywordRepository;
    }

    @Transactional(readOnly = true)
    @Override
    public List<MonitoringKeywordResponse> getMyKeywords(UUID userId) {
        Optional<MonitoringConfig> optionalConfig = configRepository
                .findByBrand_UserId(userId);

        if (optionalConfig.isEmpty()) {
            throw new UserConfigNotFoundException();
        }

        MonitoringConfig config = optionalConfig.get();

        List<MonitoringKeyword> configKeywords = keywordRepository
                .findAllByMonitoringConfig_Id(config.getId());

        return configKeywords.stream()
                .map(keyword -> new MonitoringKeywordResponse(
                        keyword.getId(),
                        keyword.getValue(),
                        keyword.getMatchType(),
                        keyword.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    @Override
    public List<MonitoringKeywordResponse> updateMyKeywords(UUID userId, MonitoringKeywordRequest request) {
        Set<String> uniqueValues = new HashSet<>();
        for (var item: request.keywords()) {
            String normalizedValue = item.value().trim().toLowerCase(Locale.ROOT);
            if (!uniqueValues.add(normalizedValue)) {
                throw new KeywordsDuplicateException();
            }
        }

        MonitoringConfig userConfig = configRepository.findByBrand_UserId(userId)
                .orElseThrow(UserConfigNotFoundException::new);

        keywordRepository.deleteAllByMonitoringConfig_Id(userConfig.getId());

        List<MonitoringKeyword> newKeywords = new ArrayList<>();

        request.keywords().forEach(
                keywordItem -> {
                    Instant now = Instant.now();
                    newKeywords.add(
                            MonitoringKeyword.builder()
                                    .value(keywordItem.value())
                                    .matchType(keywordItem.matchType())
                                    .monitoringConfig(userConfig)
                                    .createdAt(now)
                                    .build()
                    );
                }
        );

        List<MonitoringKeyword> savedKeywords = keywordRepository.saveAll(newKeywords);

        return savedKeywords.stream()
                .map(keyword ->
                    new MonitoringKeywordResponse(
                            keyword.getId(),
                            keyword.getValue(),
                            keyword.getMatchType(),
                            keyword.getCreatedAt()
                    )
                )
                .toList();
    }
}
