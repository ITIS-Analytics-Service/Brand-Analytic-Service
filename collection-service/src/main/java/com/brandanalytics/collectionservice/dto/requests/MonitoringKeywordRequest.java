package com.brandanalytics.collectionservice.dto.requests;

import com.brandanalytics.collectionservice.models.MatchType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MonitoringKeywordRequest(
        @Valid
        @NotEmpty
        @Size(max = 50)
        List<KeywordItem> keywords
) {

    public record KeywordItem(
            @NotBlank
            @Size(max = 100)
            String value,
            @NotNull
            MatchType matchType
    ) {}
}
