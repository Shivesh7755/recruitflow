package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.EmailDraftResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.entity.Candidate;
import com.jpitstaffing.recruitflow.entity.JobPost;
import com.jpitstaffing.recruitflow.entity.OutreachLog;

import java.util.LinkedHashSet;

/** Converts entities to response DTOs so entities are never exposed through the API. */
public final class EntityMapper {

    static final String SIMULATION_NOTE = "Simulated send only - no real e-mail was delivered.";

    private EntityMapper() {
    }

    public static CandidateResponse toResponse(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getFullName(),
                candidate.getEmail(),
                candidate.getPhone(),
                candidate.getPrimaryRole(),
                candidate.getYearsOfExperience(),
                candidate.getWorkAuthorization(),
                candidate.getCurrentLocation(),
                new LinkedHashSet<>(candidate.getSkills()),
                candidate.getCreatedAt());
    }

    public static JobPostResponse toResponse(JobPost job) {
        return new JobPostResponse(
                job.getId(),
                job.getActivityId(),
                job.getPostUrl(),
                job.getTitle(),
                job.getLocation(),
                job.getDescription(),
                job.getPostedAt(),
                job.getRecruiterName(),
                job.getRecruiterCompany(),
                job.getRecruiterEmail(),
                job.getRecruiterLinkedInUrl(),
                job.getCreatedAt());
    }

    public static EmailDraftResponse toResponse(OutreachLog log) {
        return new EmailDraftResponse(
                log.getId(),
                log.getCandidateId(),
                log.getJobId(),
                log.getTemplateType(),
                log.getRecipientEmail(),
                log.getSubject(),
                log.getBody(),
                log.getStatus(),
                log.getSentAt(),
                SIMULATION_NOTE);
    }
}
