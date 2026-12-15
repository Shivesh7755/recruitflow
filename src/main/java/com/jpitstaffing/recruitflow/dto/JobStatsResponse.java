package com.jpitstaffing.recruitflow.dto;

import java.util.Map;

/** Simple grouped statistics over all stored job posts. */
public record JobStatsResponse(
        long totalJobs,
        Map<String, Long> jobsByRecruiterCompany,
        Map<String, Long> jobsByLocation) {
}
