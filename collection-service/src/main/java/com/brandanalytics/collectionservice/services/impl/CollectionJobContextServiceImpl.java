package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.CollectionJobContext;
import com.brandanalytics.collectionservice.dto.requests.CollectionRequest;
import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.models.Exclusion;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJob;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobSource;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringConfig;
import com.brandanalytics.collectionservice.models.monitorings.MonitoringKeyword;
import com.brandanalytics.collectionservice.repositories.*;
import com.brandanalytics.collectionservice.services.CollectionJobContextService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CollectionJobContextServiceImpl implements CollectionJobContextService {

    private final CollectionJobRepository collectionJobRepository;
    private final CollectionJobSourceRepository jobSourceRepository;
    private final MonitoringConfigRepository monitoringConfigRepository;
    private final MonitoringKeywordRepository monitoringKeywordRepository;
    private final ExclusionRepository exclusionRepository;

    @Transactional(readOnly = true)
    @Override
    public CollectionJobContext load(UUID jobId) {
        CollectionJob job = collectionJobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Collection job not found: " + jobId
                ));

        UUID brandId = job.getBrand().getId();

        MonitoringConfig config = monitoringConfigRepository
                .findByBrand_Id(brandId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Monitoring config not found for brand: " + brandId
                ));

        List<MonitoringKeyword> keywords =
                monitoringKeywordRepository.findAllByMonitoringConfig_Id(config.getId());

        List<Exclusion> exclusions =
                exclusionRepository.findAllByBrand_Id(brandId);

        List<CollectionJobSource> sources =
                jobSourceRepository.findAllByJob_Id(jobId);

        if (keywords.isEmpty()) {
            throw new IllegalStateException(
                    "No monitoring keywords configured for brand: " + brandId
            );
        }

        if (sources.isEmpty()) {
            throw new IllegalStateException(
                    "No sources configured for collection job: " + jobId
            );
        }

        List<MonitoringKeywordRequest.KeywordItem> keywordItems =
                keywords.stream()
                        .map(keyword -> new MonitoringKeywordRequest.KeywordItem(
                                keyword.getValue(),
                                keyword.getMatchType()
                        ))
                        .toList();

        List<ExclusionRequest> exclusionItems =
                exclusions.stream()
                        .map(exclusion -> new ExclusionRequest(
                                exclusion.getType(),
                                exclusion.getValue()
                        ))
                        .toList();

        CollectionRequest request = new CollectionRequest(
                job.getRequestedSince(),
                job.getRequestedUntil(),
                keywordItems,
                exclusionItems
        );

        return new CollectionJobContext(
                job.getId(),
                brandId,
                request,
                sources
        );
    }
}
