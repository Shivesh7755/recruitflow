package com.jpitstaffing.recruitflow.dto;

import java.util.List;

/** Summary returned after importing job posts from JSON. */
public record ImportResultResponse(
        int received,
        int imported,
        int duplicatesSkipped,
        int invalidSkipped,
        List<String> messages,
        List<JobPostResponse> importedJobs) {
}
