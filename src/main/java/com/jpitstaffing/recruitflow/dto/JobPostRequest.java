package com.jpitstaffing.recruitflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * JSON body used to create, update or import a job post.
 * <p>
 * Posting time: send either {@code postedAt} (ISO-8601, e.g. 2026-12-09T10:15:30Z) or the convenience field
 * {@code postedHoursAgo}. If both are missing the post is treated as posted "now".
 * Recruiter fields are optional; when blank they are extracted from the description.
 */
public record JobPostRequest(
        @NotBlank(message = "activityId is required")
        @Size(max = 64, message = "activityId must be at most 64 characters")
        String activityId,

        @NotBlank(message = "postUrl is required")
        @Size(max = 500, message = "postUrl must be at most 500 characters")
        @Pattern(regexp = "^https?://\\S+$", message = "postUrl must start with http:// or https://")
        String postUrl,

        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "location is required")
        @Size(max = 120, message = "location must be at most 120 characters")
        String location,

        @NotBlank(message = "description is required")
        @Size(max = 10000, message = "description must be at most 10000 characters")
        String description,

        Instant postedAt,

        @Min(value = 0, message = "postedHoursAgo cannot be negative")
        Integer postedHoursAgo,

        @Size(max = 120, message = "recruiterName must be at most 120 characters")
        String recruiterName,

        @Size(max = 120, message = "recruiterCompany must be at most 120 characters")
        String recruiterCompany,

        @Email(message = "recruiterEmail must be a valid e-mail address")
        @Size(max = 180, message = "recruiterEmail must be at most 180 characters")
        String recruiterEmail,

        @Size(max = 300, message = "recruiterLinkedInUrl must be at most 300 characters")
        String recruiterLinkedInUrl) {
}
