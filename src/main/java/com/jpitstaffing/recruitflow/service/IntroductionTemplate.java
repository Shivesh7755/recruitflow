package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;

/** First contact: introduce the candidate for a C2C opening. */
public class IntroductionTemplate extends AbstractOutreachTemplate {

    public static final String TYPE = "INTRODUCTION";

    public IntroductionTemplate(OutreachSignature signature) {
        super(signature);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public String subject(CandidateResponse candidate, JobPostResponse job) {
        return "C2C Submission: " + candidate.primaryRole() + " for " + job.title();
    }

    @Override
    protected String content(CandidateResponse candidate, JobPostResponse job) {
        return "I came across your post for the \"" + job.title() + "\" position (" + job.location()
                + ") and would like to submit a Corp-to-Corp consultant for your consideration.\n\n"
                + "Candidate summary:\n" + candidateSummary(candidate) + "\n\n"
                + "If the requirement is still open, please let me know the C2C rate range and the interview "
                + "process, and I will share the resume and availability right away.";
    }
}
