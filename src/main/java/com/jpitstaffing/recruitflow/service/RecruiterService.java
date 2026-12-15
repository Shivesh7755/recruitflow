package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import com.jpitstaffing.recruitflow.dto.TextExtractRequest;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exposes recruiter extraction for stored jobs and for pasted text. */
@Service
public class RecruiterService {

    private final JobPostRepository jobRepository;
    private final RecruiterExtractor recruiterExtractor;

    public RecruiterService(JobPostRepository jobRepository, RecruiterExtractor recruiterExtractor) {
        this.jobRepository = jobRepository;
        this.recruiterExtractor = recruiterExtractor;
    }

    @Transactional(readOnly = true)
    public RecruiterInfo extractForJob(Long jobId) {
        String description = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job post", jobId))
                .getDescription();
        return recruiterExtractor.extract(description);
    }

    public RecruiterInfo extractFromText(TextExtractRequest request) {
        return recruiterExtractor.extract(request.text());
    }
}
