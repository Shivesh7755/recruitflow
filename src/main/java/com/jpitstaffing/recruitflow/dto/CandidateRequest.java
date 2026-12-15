package com.jpitstaffing.recruitflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** JSON body used to create or update a candidate. */
public record CandidateRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = 120, message = "fullName must be at most 120 characters")
        String fullName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid e-mail address")
        @Size(max = 180, message = "email must be at most 180 characters")
        String email,

        @Size(max = 30, message = "phone must be at most 30 characters")
        String phone,

        @NotBlank(message = "primaryRole is required")
        @Size(max = 120, message = "primaryRole must be at most 120 characters")
        String primaryRole,

        @NotNull(message = "yearsOfExperience is required")
        @Min(value = 0, message = "yearsOfExperience cannot be negative")
        @Max(value = 50, message = "yearsOfExperience must be 50 or less")
        Integer yearsOfExperience,

        @Size(max = 60, message = "workAuthorization must be at most 60 characters")
        String workAuthorization,

        @Size(max = 120, message = "currentLocation must be at most 120 characters")
        String currentLocation,

        @Size(max = 30, message = "a candidate can have at most 30 skills")
        Set<String> skills) {
}
