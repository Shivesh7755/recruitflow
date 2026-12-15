package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;

/** Polite reminder sent some time after the introduction. */
public class FollowUpTemplate extends AbstractOutreachTemplate {

    public static final String TYPE = "FOLLOW_UP";

    public FollowUpTemplate(OutreachSignature signature) {
        super(signature);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public String subject(CandidateResponse candidate, JobPostResponse job) {
        return "Following up: " + candidate.primaryRole() + " for " + job.title();
    }

    @Override
    protected String content(CandidateResponse candidate, JobPostResponse job) {
        return "I am following up on my earlier note about the \"" + job.title() + "\" position ("
                + job.location() + "). " + candidate.fullName() + " is still available and interested.\n\n"
                + "Candidate summary:\n" + candidateSummary(candidate) + "\n\n"
                + "Please let me know whether the role is still open and if you would like to move forward.";
    }
}
