package com.brandanalytics.collectionservice.controllers;

import com.brandanalytics.collectionservice.dto.requests.MonitoringJobRequest;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobDetailsResponse;
import com.brandanalytics.collectionservice.dto.responses.CollectionJobResponse;
import com.brandanalytics.collectionservice.models.collection_job.CollectionJobStatus;
import com.brandanalytics.collectionservice.services.CollectionJobService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/monitoring-jobs")
@RequiredArgsConstructor
@Validated
public class MonitoringJobController {

    private final CollectionJobService collectionJobService;

    @PostMapping
    public ResponseEntity<CollectionJobResponse> createManualJob(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody MonitoringJobRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        CollectionJobResponse response = collectionJobService
                .createManualJob(userId, request);

        return ResponseEntity.accepted().body(response);
    }

    @GetMapping
    public ResponseEntity<Page<CollectionJobResponse>> getMyJobs(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) CollectionJobStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ){
        UUID userId = UUID.fromString(jwt.getSubject());

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return ResponseEntity.ok(
                collectionJobService.getMyJobs(userId, status, pageable)
        );
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<CollectionJobDetailsResponse> getMyJob(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID jobId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(collectionJobService.getMyJob(userId, jobId));
    }
}
