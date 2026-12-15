package com.jpitstaffing.recruitflow.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jpitstaffing.recruitflow.dto.CandidateRequest;
import com.jpitstaffing.recruitflow.dto.ImportResultResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.service.CandidateService;
import com.jpitstaffing.recruitflow.service.JobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Loads the demo candidates and the SAMPLE LinkedIn-style posts at start-up when
 * {@code recruitflow.seed.enabled=true}. The posts are made-up examples, not live LinkedIn data.
 */
@Component
@ConditionalOnProperty(name = "recruitflow.seed.enabled", havingValue = "true")
public class SampleDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private final ObjectMapper objectMapper;
    private final CandidateService candidateService;
    private final JobService jobService;

    public SampleDataLoader(ObjectMapper objectMapper, CandidateService candidateService, JobService jobService) {
        this.objectMapper = objectMapper;
        this.candidateService = candidateService;
        this.jobService = jobService;
    }

    @Override
    public void run(String... args) throws IOException {
        List<CandidateRequest> candidates = readJson("sample-data/candidates.json",
                new TypeReference<List<CandidateRequest>>() { });
        int createdCandidates = 0;
        for (CandidateRequest candidate : candidates) {
            try {
                candidateService.create(candidate);
                createdCandidates++;
            } catch (DuplicateResourceException ex) {
                log.info("Sample candidate skipped: {}", ex.getMessage());
            }
        }

        List<JobPostRequest> jobs = readJson("sample-data/jobs.json", new TypeReference<List<JobPostRequest>>() { });
        ImportResultResponse result = jobService.importJobs(jobs);
        log.info("Sample data loaded: {} candidates, {} jobs imported, {} duplicates skipped, {} invalid skipped",
                createdCandidates, result.imported(), result.duplicatesSkipped(), result.invalidSkipped());
    }

    private <T> T readJson(String classpathLocation, TypeReference<T> type) throws IOException {
        try (InputStream input = new ClassPathResource(classpathLocation).getInputStream()) {
            return objectMapper.readValue(input, type);
        }
    }
}
