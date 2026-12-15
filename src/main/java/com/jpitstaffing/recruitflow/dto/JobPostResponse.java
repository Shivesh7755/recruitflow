package com.jpitstaffing.recruitflow.dto;

import java.time.Instant;

/** Job post data returned by the API. */
public record JobPostResponse(
        Long id,
        String activityId,
        String postUrl,
        String title,
        String location,
        String description,
        Instant postedAt,
        String recruiterName,
        String recruiterCompany,
        String recruiterEmail,
        String recruiterLinkedInUrl,
        Instant createdAt) {
}
