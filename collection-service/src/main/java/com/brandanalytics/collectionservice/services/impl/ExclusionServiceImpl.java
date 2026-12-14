package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.responses.ExclusionResponse;
import com.brandanalytics.collectionservice.exceptions.ExclusionAlreadyExistsException;
import com.brandanalytics.collectionservice.exceptions.ExclusionNotFoundException;
import com.brandanalytics.collectionservice.exceptions.UserBrandNotFoundException;
import com.brandanalytics.collectionservice.models.Brand;
import com.brandanalytics.collectionservice.models.Exclusion;
import com.brandanalytics.collectionservice.repositories.BrandRepository;
import com.brandanalytics.collectionservice.repositories.ExclusionRepository;
import com.brandanalytics.collectionservice.services.ExclusionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ExclusionServiceImpl implements ExclusionService {

    private final ExclusionRepository exclusionRepository;

    private final BrandRepository brandRepository;

    public ExclusionServiceImpl(ExclusionRepository exclusionRepository, BrandRepository brandRepository) {
        this.exclusionRepository = exclusionRepository;
        this.brandRepository = brandRepository;
    }


    @Transactional(readOnly = true)
    @Override
    public List<ExclusionResponse> getMyExclusions(UUID userId) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        List<Exclusion> exclusions = exclusionRepository.findAllByBrand_Id(brand.getId());
        return exclusions.stream()
                .map(exclusion ->
                    new ExclusionResponse(
                            exclusion.getId(),
                            exclusion.getType(),
                            exclusion.getValue(),
                            exclusion.getCreatedAt()
                    )
                )
                .toList();
    }

    @Transactional
    @Override
    public ExclusionResponse addExclusion(UUID userId, ExclusionRequest request) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        if(exclusionRepository.existsByBrand_IdAndTypeAndValue(
                brand.getId(),
                request.type(),
                request.value())
        ) {
            throw new ExclusionAlreadyExistsException();
        }

        Exclusion exclusion = Exclusion.builder()
                .brand(brand)
                .type(request.type())
                .value(request.value())
                .createdAt(Instant.now())
                .build();

        Exclusion savedExclusion = exclusionRepository.save(exclusion);

        return new ExclusionResponse(
                savedExclusion.getId(),
                savedExclusion.getType(),
                savedExclusion.getValue(),
                savedExclusion.getCreatedAt()
        );
    }

    @Transactional
    @Override
    public void deleteExclusion(UUID userId, UUID exclusionId) {
        Brand brand = brandRepository.findByUserId(userId)
                .orElseThrow(UserBrandNotFoundException::new);

        Exclusion exclusion = exclusionRepository
                .findByIdAndBrand_Id(exclusionId, brand.getId())
                .orElseThrow(ExclusionNotFoundException::new);
        exclusionRepository.delete(exclusion);
    }
}
