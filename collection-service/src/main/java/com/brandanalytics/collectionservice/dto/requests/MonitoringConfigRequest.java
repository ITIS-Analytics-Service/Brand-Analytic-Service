package com.brandanalytics.collectionservice.dto.requests;

import jakarta.validation.constraints.*;

import java.util.List;

public record MonitoringConfigRequest(
        @NotBlank
        @Size(max = 100)
        String brandName,

        @Min(5)
        @Max(1440)
        Integer intervalMinutes,

        @NotNull
        Boolean monitoringActive,

        @NotEmpty
        List<@NotBlank String> selectedSources
) {
}
