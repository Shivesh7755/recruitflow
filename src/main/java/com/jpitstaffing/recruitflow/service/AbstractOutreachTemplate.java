package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;

import java.util.stream.Collectors;

/**
 * Shared skeleton of every outreach e-mail (template-method pattern): greeting, then the style-specific
 * paragraphs from {@link #content}, then the sign-off. Subclasses only write what is different.
 */
public abstract class AbstractOutreachTemplate implements OutreachTemplate {

    private final OutreachSignature signature;

    protected AbstractOutreachTemplate(OutreachSignature signature) {
        this.signature = signature;
    }

    @Override
    public final String body(CandidateResponse candidate, JobPostResponse job) {
        return greeting(job) + "\n\n"
                + content(candidate, job) + "\n\n"
                + "Thank you for your time.\n\n"
                + "Best regards,\n"
                + signature.senderName() + "\n"
                + signature.senderCompany();
    }

    /** The paragraphs between the greeting and the sign-off. */
    protected abstract String content(CandidateResponse candidate, JobPostResponse job);

    protected String candidateSummary(CandidateResponse candidate) {
        String skills = candidate.skills() == null || candidate.skills().isEmpty()
                ? "Not specified"
                : candidate.skills().stream().collect(Collectors.joining(", "));
        StringBuilder summary = new StringBuilder();
        summary.append("- Candidate: ").append(candidate.fullName()).append("\n");
        summary.append("- Primary role: ").append(candidate.primaryRole()).append("\n");
        summary.append("- Experience: ").append(candidate.yearsOfExperience()).append(" years\n");
        summary.append("- Key skills: ").append(skills);
        if (TextUtils.trimToNull(candidate.currentLocation()) != null) {
            summary.append("\n- Location: ").append(candidate.currentLocation());
        }
        if (TextUtils.trimToNull(candidate.workAuthorization()) != null) {
            summary.append("\n- Work authorization: ").append(candidate.workAuthorization());
        }
        return summary.toString();
    }

    private String greeting(JobPostResponse job) {
        String name = TextUtils.trimToNull(job.recruiterName());
        return name == null ? "Hello Hiring Team," : "Hello " + name + ",";
    }
}
