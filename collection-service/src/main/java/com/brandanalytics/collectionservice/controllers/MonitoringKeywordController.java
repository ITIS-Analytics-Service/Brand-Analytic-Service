package com.brandanalytics.collectionservice.controllers;

import com.brandanalytics.collectionservice.dto.requests.MonitoringKeywordRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringKeywordResponse;
import com.brandanalytics.collectionservice.services.MonitoringKeywordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/brands/me/keywords")
@RequiredArgsConstructor
public class MonitoringKeywordController {

    private final MonitoringKeywordService monitoringKeywordService;

    @GetMapping
    public ResponseEntity<List<MonitoringKeywordResponse>> getMyKeywords(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        List<MonitoringKeywordResponse> response = monitoringKeywordService.getMyKeywords(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping
    public ResponseEntity<List<MonitoringKeywordResponse>> updateMyKeywords(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MonitoringKeywordRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        List<MonitoringKeywordResponse> response = monitoringKeywordService.updateMyKeywords(userId, request);
        return ResponseEntity.ok(response);
    }
}
