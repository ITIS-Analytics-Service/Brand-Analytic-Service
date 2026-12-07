package com.brandanalytics.collectionservice.controllers;

import com.brandanalytics.collectionservice.dto.requests.MonitoringConfigRequest;
import com.brandanalytics.collectionservice.dto.responses.MonitoringConfigResponse;
import com.brandanalytics.collectionservice.services.MonitoringConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/brands/me")
@RequiredArgsConstructor
public class MonitoringConfigController {

    private final MonitoringConfigService monitoringConfigService;

    @GetMapping
    public ResponseEntity<MonitoringConfigResponse> getMyConfig(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());

        MonitoringConfigResponse response = monitoringConfigService.getMyConfig(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping
    public ResponseEntity<MonitoringConfigResponse> updateMyConfig(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MonitoringConfigRequest request) {
        UUID userId = UUID.fromString(jwt.getSubject());

        MonitoringConfigResponse response = monitoringConfigService.updateMyConfig(userId, request);
        return ResponseEntity.ok(response);
    }
}
