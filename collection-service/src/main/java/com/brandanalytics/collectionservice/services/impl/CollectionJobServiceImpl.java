package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.CollectionPeriod;
import com.brandanalytics.collectionservice.dto.requests.MonitoringJobRequest;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobDetailsResponse;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobResponse;
import com.brandanalytics.collectionservice.exceptions.*;
import com.brandanalytics.collectionservice.mapper.CollectionJobMapper;
import com.brandanalytics.collectionservice.models.Brand;
import com.brandanalytics.collectionservice.models.collection_job.*;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfigSource;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringKeyword;
import com.brandanalytics.collectionservice.repositories.*;
import com.brandanalytics.collectionservice.services.CollectionJobService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class CollectionJobServiceImpl implements CollectionJobService {

    private final BrandRepository brandRepository;

    private final MonitoringConfigRepository monitoringConfigRepository;

    private final MonitoringKeywordRepository monitoringKeywordRepository;

    private final MonitoringConfigSourceRepository configSourceRepository;

    private final CollectionJobRepository collectionJobRepository;

    private final CollectionJobSourceRepository collectionJobSourceRepository;

    private final CollectionJobMapper jobMapper;

    private static final int DEFAULT_PERIOD_DAYS = 30;

    private static final int MAX_PERIOD_DAYS = 90;

    private static final int FUTURE_TOLERANCE_MINUTES = 5;


    public CollectionJobServiceImpl(BrandRepository brandRepository, MonitoringConfigRepository monitoringConfigRepository, MonitoringKeywordRepository monitoringKeywordRepository, MonitoringConfigSourceRepository configSourceRepository, CollectionJobRepository collectionJobRepository, CollectionJobSourceRepository collectionJobSourceRepository, CollectionJobMapper jobMapper) {
        this.brandRepository = brandRepository;
        this.monitoringConfigRepository = monitoringConfigRepository;
        this.monitoringKeywordRepository = monitoringKeywordRepository;
        this.configSourceRepository = configSourceRepository;
        this.collectionJobRepository = collectionJobRepository;
        this.collectionJobSourceRepository = collectionJobSourceRepository;
        this.jobMapper = jobMapper;
    }

    @Transactional
    @Override
    public boolean createScheduledJob(UUID configId) {
        MonitoringConfig config = monitoringConfigRepository
                .findByIdForUpdate(configId)
                .orElse(null);

        if (config == null) {
            return false;
        }

        Instant now = Instant.now();
        if (!config.isMonitoringActive() || config.getIntervalMinutes() == null
                || config.getNextRunAt() == null || config.getNextRunAt().isAfter(now)) {
            return false;
        }

        Brand brand = config.getBrand();

        if (collectionJobRepository.existsByBrand_IdAndStatusIn(
                brand.getId(),
                List.of(CollectionJobStatus.PENDING, CollectionJobStatus.RUNNING)
        )) {
            return false;
        }

        List<MonitoringKeyword> keywords = monitoringKeywordRepository
                .findAllByMonitoringConfig_Id(config.getId());
        List<MonitoringConfigSource> configSources = configSourceRepository
                .findAllByConfig_Id(config.getId());

        if (keywords.isEmpty() || configSources.isEmpty()) {
            log.warn(
                    "Scheduled collection skipped: config {} has no keywords or sources",
                    configId
            );
            config.setNextRunAt(now.plus(config.getIntervalMinutes(), ChronoUnit.MINUTES));
            monitoringConfigRepository.save(config);
            return false;
        }

        Instant since = config.getLastCoveredUntil() != null
                ? config.getLastCoveredUntil()
                : config.getMonitoringStartedAt();

        if (!since.isBefore(now)) {
            config.setNextRunAt(
                    now.plus(config.getIntervalMinutes(), ChronoUnit.MINUTES)
            );
            monitoringConfigRepository.save(config);
            return false;
        }

        Instant until = since.plus(MAX_PERIOD_DAYS, ChronoUnit.DAYS);

        if (until.isAfter(now)) {
            until = now;
        }

        CollectionPeriod period = new CollectionPeriod(since, until);

        CollectionJob job = CollectionJob.builder()
                .brand(brand)
                .triggerType(CollectionJobTrigger.SCHEDULED)
                .status(CollectionJobStatus.PENDING)
                .requestedSince(period.since())
                .requestedUntil(period.until())
                .createdAt(now)
                .build();

        CollectionJob savedJob = collectionJobRepository.save(job);

        List<CollectionJobSource> jobSources = new ArrayList<>();

        for (MonitoringConfigSource configSource: configSources) {
            CollectionJobSource jobSource = CollectionJobSource.builder()
                    .job(savedJob)
                    .sourceCode(configSource.getSource().getCode())
                    .status(CollectionJobSourceStatus.PENDING)
                    .build();
            jobSources.add(jobSource);
        }

        collectionJobSourceRepository.saveAll(jobSources);

        config.setNextRunAt(
                now.plus(config.getIntervalMinutes(), ChronoUnit.MINUTES)
        );

        monitoringConfigRepository.save(config);

        log.info(
                "Scheduled collection job {} created for brand {}",
                savedJob.getId(),
                brand.getId()
        );

        return true;
    }

    @Transactional
    @Override
    public CollectionJobResponse createManualJob(UUID userId, MonitoringJobRequest request) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        MonitoringConfig config = monitoringConfigRepository
                .findByBrandUserIdForUpdate(brand.getUserId())
                .orElseThrow(UserConfigNotFoundException::new);

        List<MonitoringKeyword> keywords = monitoringKeywordRepository
                .findAllByMonitoringConfig_Id(config.getId());

        if (keywords.isEmpty()) {
            throw new MonitoringKeywordsNotFoundException();
        }

        List<MonitoringConfigSource> configSources = configSourceRepository.findAllByConfig_Id(config.getId());

        if (configSources.isEmpty()) {
            throw new MonitoringSourcesNotFoundException();
        }

        if (collectionJobRepository.existsByBrand_IdAndStatusIn(
                brand.getId(),
                List.of(CollectionJobStatus.PENDING, CollectionJobStatus.RUNNING))
        ) {
            throw new ActiveCollectionJobAlreadyExistsException();
        }

        Instant now = Instant.now();

        CollectionPeriod period = resolvePeriod(request, config, now);

        CollectionJob job = CollectionJob.builder()
                .brand(brand)
                .triggerType(CollectionJobTrigger.MANUAL)
                .status(CollectionJobStatus.PENDING)
                .requestedSince(period.since())
                .requestedUntil(period.until())
                .createdAt(now)
                .build();

        CollectionJob savedJob = collectionJobRepository.save(job);

        List<CollectionJobSource> jobSources = new ArrayList<>();
        configSources.forEach(
                configSource -> {
                    CollectionJobSource jobSource = CollectionJobSource.builder()
                            .job(savedJob)
                            .sourceCode(configSource.getSource().getCode())
                            .status(CollectionJobSourceStatus.PENDING)
                            .build();

                    jobSources.add(jobSource);
                }
        );
        collectionJobSourceRepository.saveAll(jobSources);

        return jobMapper.toResponse(savedJob);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CollectionJobResponse> getMyJobs(UUID userId, CollectionJobStatus status, Pageable pageable) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        Page<CollectionJob> jobs;
        if (status == null) {
            jobs = collectionJobRepository.findAllByBrand_Id(brand.getId(), pageable);
        } else {
            jobs = collectionJobRepository.findAllByBrand_IdAndStatus(brand.getId(), status, pageable);
        }

        return jobs.map(jobMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public CollectionJobDetailsResponse getMyJob(UUID userId, UUID jobId) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        CollectionJob job = collectionJobRepository
                .findByIdAndBrand_Id(jobId, brand.getId())
                .orElseThrow(UserCollectionJobNotFoundException::new);

        List<CollectionJobSource> sources = collectionJobSourceRepository
                .findAllByJob_Id(job.getId());

        return jobMapper.toDetailsResponse(job, sources);
    }

    private CollectionPeriod resolvePeriod(
            MonitoringJobRequest request,
            MonitoringConfig config,
            Instant now
    ) {
        Instant since = request.since();
        Instant until = request.until();

        if (since == null && until == null) {
            since = config.getLastCoveredUntil() != null
                    ? config.getLastCoveredUntil()
                    : now.minus(DEFAULT_PERIOD_DAYS, ChronoUnit.DAYS);
            until = now;

        } else if (since == null || until == null) {
            throw new InvalidCollectionPeriodException(
                    "Both since and until must be provided"
            );
        }
        if (since.isAfter(now)) {
            throw new InvalidCollectionPeriodException(
                    "Since cannot be in the future"
            );
        }

        if (!since.isBefore(until)) {
            throw new InvalidCollectionPeriodException(
                    "Since must be earlier than until"
            );
        }

        if (until.isAfter(now.plus(FUTURE_TOLERANCE_MINUTES, ChronoUnit.MINUTES))) {
            throw new InvalidCollectionPeriodException(
                    "Until cannot be more than " + FUTURE_TOLERANCE_MINUTES + " minutes in the future"
            );
        }

        if (Duration.between(since, until).compareTo(
                Duration.ofDays(MAX_PERIOD_DAYS)) > 0) {
            throw new InvalidCollectionPeriodException(
                    "Collection period cannot exceed 90 days"
            );
        }

        return new CollectionPeriod(since, until);
    }

}
