package com.brandanalytics.collectionservice.services.impl;

import com.brandanalytics.collectionservice.dto.responses.SourceResponse;
import com.brandanalytics.collectionservice.models.Source;
import com.brandanalytics.collectionservice.repositories.SourceRepository;
import com.brandanalytics.collectionservice.services.SourceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class SourceServiceImpl implements SourceService {

    private final SourceRepository sourceRepository;

    public SourceServiceImpl(SourceRepository sourceRepository) {
        this.sourceRepository = sourceRepository;
    }

    @Transactional(readOnly = true)
    @Override
    public List<SourceResponse> getAvailableSources() {
        List<Source> sources = sourceRepository.findAllByEnabledTrue();

        return sources.stream()
                .map(source -> new SourceResponse(
                        source.getCode(),
                        source.getName()
                ))
                .toList();
    }
}
