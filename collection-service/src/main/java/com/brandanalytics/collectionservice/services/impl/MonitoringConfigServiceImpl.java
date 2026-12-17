package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.requests.MonitoringConfigRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringConfigResponse;
import com.brandanalytics.collectionservice.exceptions.InvalidMonitoringSourcesException;
import com.brandanalytics.collectionservice.exceptions.UserConfigNotFoundException;
import com.brandanalytics.collectionservice.mapper.MonitorConfigMapper;
import com.brandanalytics.collectionservice.models.*;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfigSource;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfigSourceId;
import com.brandanalytics.collectionservice.repositories.BrandRepository;
import com.brandanalytics.collectionservice.repositories.MonitoringConfigRepository;
import com.brandanalytics.collectionservice.repositories.MonitoringConfigSourceRepository;
import com.brandanalytics.collectionservice.repositories.SourceRepository;
import com.brandanalytics.collectionservice.services.MonitoringConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
public class MonitoringConfigServiceImpl implements MonitoringConfigService {

    private final MonitoringConfigRepository monitoringConfigRepository;

    private final MonitoringConfigSourceRepository monitoringConfigSourceRepository;

    private final BrandRepository brandRepository;

    private final MonitorConfigMapper monitorConfigMapper;

    private final SourceRepository sourceRepository;

    public MonitoringConfigServiceImpl(MonitoringConfigRepository repository, MonitoringConfigSourceRepository monitoringConfigSourceRepository, BrandRepository brandRepository, MonitorConfigMapper monitorConfigMapper, SourceRepository sourceRepository) {
        this.monitoringConfigRepository = repository;
        this.monitoringConfigSourceRepository = monitoringConfigSourceRepository;
        this.brandRepository = brandRepository;
        this.monitorConfigMapper = monitorConfigMapper;
        this.sourceRepository = sourceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public MonitoringConfigResponse getMyConfig(UUID userId) {
        MonitoringConfig config = monitoringConfigRepository.findByBrand_UserId(userId)
                .orElseThrow(() -> new UserConfigNotFoundException("User's config doesn't exist"));

        List<MonitoringConfigSource> configSources = monitoringConfigSourceRepository.findAllByConfig_Id(config.getId());
        List<String> selectedSources = new ArrayList<>();
        configSources.forEach(cs ->
                selectedSources.add(cs.getSource().getCode())
        );

        return monitorConfigMapper.toDto(config, selectedSources);
    }

    @Override
    @Transactional
    public MonitoringConfigResponse updateMyConfig(UUID userId, MonitoringConfigRequest request) {
        List<String> selectedSources = request.selectedSources();

        if (selectedSources == null || selectedSources.isEmpty()) {
            throw new InvalidMonitoringSourcesException();
        }

        List<Source> sources = sourceRepository.findAllByCodeInAndEnabledTrue(selectedSources);
        validateSourceOnUniqueAndSize(sources, selectedSources);


        Brand brand = createOrUpdateBrand(userId, request);

        MonitoringConfig config = createOrUpdateMonitoringConfig(userId, brand, request);


        monitoringConfigSourceRepository.deleteAllByConfig_Id(config.getId());

        sources.forEach(
                source -> {
                    MonitoringConfigSourceId configSourceId = MonitoringConfigSourceId.builder()
                            .configId(config.getId())
                            .sourceCode(source.getCode())
                            .build();

                    MonitoringConfigSource configSource = MonitoringConfigSource.builder()
                            .id(configSourceId)
                            .config(config)
                            .source(source)
                            .build();

                    monitoringConfigSourceRepository.save(configSource);
                }
        );

        return monitorConfigMapper.toDto(config, selectedSources);
    }

    private Brand createOrUpdateBrand(UUID userId, MonitoringConfigRequest request) {
        Optional<Brand> optionalBrand =
                brandRepository.findByUserId(userId);

        Instant now = Instant.now();

        Brand brand;

        if (optionalBrand.isEmpty()) {
            brand = Brand.builder()
                    .userId(userId)
                    .name(request.brandName())
                    .createdAt(now)
                    .build();
        } else {
            brand = optionalBrand.get();
            brand.setName(request.brandName());
        }

        brand.setUpdatedAt(now);

        return brandRepository.save(brand);
    }

    private MonitoringConfig createOrUpdateMonitoringConfig(
            UUID userId, Brand brand,
            MonitoringConfigRequest request
    ) {
        Optional<MonitoringConfig> optionalConfig = monitoringConfigRepository
                .findByBrandUserIdForUpdate(userId);
        MonitoringConfig config;
        Instant now = Instant.now();

        if(optionalConfig.isEmpty()) {
            config = MonitoringConfig.builder()
                    .brand(brand)
                    .intervalMinutes(request.intervalMinutes())
                    .monitoringStartedAt(now)
                    .monitoringActive(request.monitoringActive())
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
        } else {
            config = optionalConfig.get();

            boolean wasActive = config.isMonitoringActive();
            Integer previousInterval = config.getIntervalMinutes();

            config.setBrand(brand);
            config.setIntervalMinutes(request.intervalMinutes());
            config.setMonitoringActive(request.monitoringActive());
            config.setUpdatedAt(now);

            boolean isActive = request.monitoringActive();
            Integer newInterval = request.intervalMinutes();

            if (!isActive || newInterval == null) {
                config.setNextRunAt(null);
            } else if (!wasActive
                    || !newInterval.equals(previousInterval)
                    || config.getNextRunAt() == null) {
                config.setMonitoringStartedAt(now);
                config.setNextRunAt(
                        now.plus(newInterval, ChronoUnit.MINUTES)
                );
            }
        }

        if (config.isMonitoringActive()
                && config.getIntervalMinutes() != null
                && config.getNextRunAt() == null) {
            config.setNextRunAt(
                    now.plus(config.getIntervalMinutes(), ChronoUnit.MINUTES)
            );
        }
        return monitoringConfigRepository.save(config);
    }

    private void validateSourceOnUniqueAndSize(List<Source> sources, List<String> selectedSources) {
        Set<String> uniqueSources = new HashSet<>(selectedSources);
        if (uniqueSources.size() != selectedSources.size()) {
            throw new InvalidMonitoringSourcesException();
        }

        if (sources.size() != uniqueSources.size()) {
            throw new InvalidMonitoringSourcesException();
        }
    }

}
