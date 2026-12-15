package com.jpitstaffing.recruitflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** JSON body for extracting recruiter details from free text. */
public record TextExtractRequest(
        @NotBlank(message = "text is required")
        @Size(max = 10000, message = "text must be at most 10000 characters")
        String text) {
}
