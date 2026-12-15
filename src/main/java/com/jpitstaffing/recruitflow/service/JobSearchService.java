package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.JobFilterCriteria;
import com.jpitstaffing.recruitflow.dto.JobFilterResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.dto.JobStatsResponse;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Read-only job queries: relevant-C2C filtering and grouped statistics. */
@Service
public class JobSearchService {

    private static final String UNKNOWN = "Unknown";

    private final JobPostRepository jobRepository;
    private final JobFilter jobFilter;

    public JobSearchService(JobPostRepository jobRepository, JobFilter jobFilter) {
        this.jobRepository = jobRepository;
        this.jobFilter = jobFilter;
    }

    @Transactional(readOnly = true)
    public JobFilterResponse filter(JobFilterCriteria criteria) {
        List<JobPostResponse> allPosts = loadAllPosts();
        List<JobPostResponse> matches = jobFilter.filter(allPosts, criteria);
        return new JobFilterResponse(
                allPosts.size(),
                matches.size(),
                jobFilter.resolveHours(criteria.hours()),
                matches,
                jobFilter.countRejections(allPosts, criteria));
    }

    @Transactional(readOnly = true)
    public JobStatsResponse stats() {
        List<JobPostResponse> allPosts = loadAllPosts();
        return new JobStatsResponse(
                allPosts.size(),
                countBy(allPosts, post -> valueOrUnknown(post.recruiterCompany())),
                countBy(allPosts, post -> valueOrUnknown(post.location())));
    }

    private List<JobPostResponse> loadAllPosts() {
        return jobRepository.findAllByOrderByPostedAtDesc().stream()
                .map(EntityMapper::toResponse)
                .toList();
    }

    private Map<String, Long> countBy(List<JobPostResponse> posts, Function<JobPostResponse, String> classifier) {
        return posts.stream()
                .collect(Collectors.groupingBy(classifier, TreeMap::new, Collectors.counting()));
    }

    private String valueOrUnknown(String value) {
        String trimmed = TextUtils.trimToNull(value);
        return trimmed == null ? UNKNOWN : trimmed;
    }
}
