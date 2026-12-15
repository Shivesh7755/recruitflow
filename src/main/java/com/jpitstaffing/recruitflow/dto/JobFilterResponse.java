package com.jpitstaffing.recruitflow.dto;

import java.util.List;
import java.util.Map;

/** Matching jobs plus a count of why the other posts were rejected. */
public record JobFilterResponse(
        int totalPosts,
        int matchedPosts,
        int hoursBack,
        List<JobPostResponse> matches,
        Map<String, Long> rejectedByReason) {
}
