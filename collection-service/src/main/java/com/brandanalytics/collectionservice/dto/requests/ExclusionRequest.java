package com.brandanalytics.collectionservice.dto.requests;

import com.brandanalytics.collectionservice.models.ExclusionType;
import com.brandanalytics.collectionservice.validation.ValidExclusion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@ValidExclusion
public record ExclusionRequest(
        @NotNull
        ExclusionType type,
        @NotBlank
        @Size(max = 2048)
        String value
) {
}
