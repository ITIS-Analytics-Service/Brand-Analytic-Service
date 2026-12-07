package com.brandanalytics.collectionservice.controllers;

import com.brandanalytics.collectionservice.dto.responses.SourceResponse;
import com.brandanalytics.collectionservice.services.SourceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/sources")
@RequiredArgsConstructor
public class SourceController {

    private final SourceService sourceService;

    @GetMapping
    public ResponseEntity<List<SourceResponse>> getAvailableSources() {
        List<SourceResponse> response = sourceService.getAvailableSources();

        return ResponseEntity.ok(response);
    }
}
