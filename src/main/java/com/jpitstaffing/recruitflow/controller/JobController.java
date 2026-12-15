package com.jpitstaffing.recruitflow.controller;

import com.jpitstaffing.recruitflow.dto.DuplicateReportResponse;
import com.jpitstaffing.recruitflow.dto.ImportResultResponse;
import com.jpitstaffing.recruitflow.dto.JobFilterCriteria;
import com.jpitstaffing.recruitflow.dto.JobFilterResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.dto.JobStatsResponse;
import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import com.jpitstaffing.recruitflow.service.JobSearchService;
import com.jpitstaffing.recruitflow.service.JobService;
import com.jpitstaffing.recruitflow.service.RecruiterService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** REST endpoints for job posts: CRUD, JSON import, duplicate check, filtering and recruiter extraction. */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobSearchService jobSearchService;
    private final RecruiterService recruiterService;

    public JobController(JobService jobService, JobSearchService jobSearchService,
                         RecruiterService recruiterService) {
        this.jobService = jobService;
        this.jobSearchService = jobSearchService;
        this.recruiterService = recruiterService;
    }

    @PostMapping
    public ResponseEntity<JobPostResponse> create(@Valid @RequestBody JobPostRequest request) {
        JobPostResponse created = jobService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<JobPostResponse> findAll() {
        return jobService.findAll();
    }

    @GetMapping("/{id}")
    public JobPostResponse findById(@PathVariable Long id) {
        return jobService.findById(id);
    }

    @PutMapping("/{id}")
    public JobPostResponse update(@PathVariable Long id, @Valid @RequestBody JobPostRequest request) {
        return jobService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        jobService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Body is a JSON array of posts. Invalid posts and duplicates are skipped and reported. */
    @PostMapping("/import")
    public ImportResultResponse importJobs(@RequestBody List<JobPostRequest> posts) {
        return jobService.importJobs(posts);
    }

    /** Body is a JSON array of posts. Nothing is saved; the response lists which ones are duplicates. */
    @PostMapping("/duplicate-check")
    public DuplicateReportResponse checkDuplicates(@RequestBody List<JobPostRequest> posts) {
        return jobService.checkDuplicates(posts);
    }

    @GetMapping("/filter")
    public JobFilterResponse filter(@RequestParam(required = false) String role,
                                    @RequestParam(required = false) String location,
                                    @RequestParam(required = false) Integer hours) {
        return jobSearchService.filter(new JobFilterCriteria(role, location, hours));
    }

    @GetMapping("/stats")
    public JobStatsResponse stats() {
        return jobSearchService.stats();
    }

    @GetMapping("/{id}/recruiter")
    public RecruiterInfo recruiter(@PathVariable Long id) {
        return recruiterService.extractForJob(id);
    }
}
