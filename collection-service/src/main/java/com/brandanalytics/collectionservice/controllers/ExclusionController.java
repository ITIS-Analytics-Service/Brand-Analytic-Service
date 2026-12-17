package com.brandanalytics.collectionservice.controllers;

import com.brandanalytics.collectionservice.dto.requests.ExclusionRequest;
import com.brandanalytics.collectionservice.dto.responses.ExclusionResponse;
import com.brandanalytics.collectionservice.services.ExclusionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/brands/me/exclusions")
@RequiredArgsConstructor
public class ExclusionController {

    private final ExclusionService exclusionService;

    @GetMapping
    public ResponseEntity<List<ExclusionResponse>> getMyExclusions(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        List<ExclusionResponse> responses =
                exclusionService.getMyExclusions(userId);

        return ResponseEntity.ok(responses);
    }

    @PostMapping
    public ResponseEntity<ExclusionResponse> addExclusion(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ExclusionRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        ExclusionResponse response =
                exclusionService.addExclusion(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExclusion(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        exclusionService.deleteExclusion(userId, id);

        return ResponseEntity.noContent().build();
    }
}
