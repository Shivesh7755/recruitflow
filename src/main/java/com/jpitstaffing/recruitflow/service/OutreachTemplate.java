package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;

/**
 * Abstraction for an outreach e-mail style. New styles are added by writing another implementation;
 * {@link OutreachService} only talks to this interface (polymorphism).
 */
public interface OutreachTemplate {

    /** Unique upper-case name used in API requests, e.g. INTRODUCTION. */
    String type();

    String subject(CandidateResponse candidate, JobPostResponse job);

    String body(CandidateResponse candidate, JobPostResponse job);
}
