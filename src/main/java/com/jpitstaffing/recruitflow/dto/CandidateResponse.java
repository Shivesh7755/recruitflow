package com.jpitstaffing.recruitflow.dto;

import java.time.Instant;
import java.util.Set;

/** Candidate data returned by the API (entities are never exposed directly). */
public record CandidateResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String primaryRole,
        int yearsOfExperience,
        String workAuthorization,
        String currentLocation,
        Set<String> skills,
        Instant createdAt) {
}
