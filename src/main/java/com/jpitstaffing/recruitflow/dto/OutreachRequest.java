package com.jpitstaffing.recruitflow.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** JSON body for generating or (simulated) sending an outreach e-mail. */
public record OutreachRequest(
        @NotNull(message = "candidateId is required")
        @Positive(message = "candidateId must be positive")
        Long candidateId,

        @NotNull(message = "jobId is required")
        @Positive(message = "jobId must be positive")
        Long jobId,

        @Size(max = 30, message = "templateType must be at most 30 characters")
        String templateType) {
}
