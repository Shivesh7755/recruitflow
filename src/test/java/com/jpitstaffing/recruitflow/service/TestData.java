package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;

/** Builders for test objects, so each test only states what matters for it. */
final class TestData {

    static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    private TestData() {
    }

    static JobPostResponse job(String title, String location, String description, int hoursAgo) {
        return new JobPostResponse(1L, "act-" + title.hashCode(), "https://www.linkedin.com/feed/update/" + title.hashCode(),
                title, location, description, NOW.minusSeconds(hoursAgo * 3600L),
                null, null, null, null, NOW);
    }

    static JobPostResponse jobWithRecruiter(String recruiterName, String email) {
        return new JobPostResponse(5L, "act-5", "https://www.linkedin.com/feed/update/5",
                "Java Developer (C2C)", "Dallas, TX", "Java role", NOW,
                recruiterName, "Nexa Tech Solutions", email, null, NOW);
    }

    static CandidateResponse candidate() {
        return new CandidateResponse(7L, "Priya Sharma", "priya@example.com", "+1-555-0100", "Java Developer", 6,
                "H1B", "Dallas, TX", new LinkedHashSet<>(List.of("Java", "Spring Boot", "MySQL")), NOW);
    }

    static JobPostRequest request(String activityId, String url) {
        return new JobPostRequest(activityId, url, "Java Developer C2C", "Dallas, TX",
                "C2C Java role. Email: jane.doe@acme-demo.com", null, 2, null, null, null, null);
    }
}
