package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.DuplicateReportResponse;
import com.jpitstaffing.recruitflow.dto.ImportResultResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import com.jpitstaffing.recruitflow.entity.JobPost;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Business logic for job posts: CRUD, JSON import and duplicate checking. */
@Service
public class JobService {

    private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);

    private final JobPostRepository jobRepository;
    private final RecruiterExtractor recruiterExtractor;
    private final DuplicateDetector duplicateDetector;
    private final Validator validator;
    private final Clock clock;

    public JobService(JobPostRepository jobRepository, RecruiterExtractor recruiterExtractor,
                      DuplicateDetector duplicateDetector, Validator validator, Clock clock) {
        this.jobRepository = jobRepository;
        this.recruiterExtractor = recruiterExtractor;
        this.duplicateDetector = duplicateDetector;
        this.validator = validator;
        this.clock = clock;
    }

    @Transactional
    public JobPostResponse create(JobPostRequest request) {
        JobPost post = buildPost(new JobPost(), request);
        failIfDuplicate(post.getActivityId(), post.getPostUrl(), null);
        return EntityMapper.toResponse(jobRepository.save(post));
    }

    @Transactional(readOnly = true)
    public List<JobPostResponse> findAll() {
        return jobRepository.findAllByOrderByPostedAtDesc().stream()
                .map(EntityMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public JobPostResponse findById(Long id) {
        return EntityMapper.toResponse(getJob(id));
    }

    @Transactional
    public JobPostResponse update(Long id, JobPostRequest request) {
        JobPost existing = getJob(id);
        // Check BEFORE changing the managed entity, otherwise Hibernate may flush the new values first.
        failIfDuplicate(request.activityId().trim(), UrlNormalizer.normalize(request.postUrl()), id);
        buildPost(existing, request);
        return EntityMapper.toResponse(jobRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        jobRepository.delete(getJob(id));
    }

    /**
     * Imports many posts from JSON. Invalid posts and duplicates are skipped (and reported); every other post is
     * saved. Nothing is thrown for a bad individual post so one typo does not block the whole file.
     */
    @Transactional
    public ImportResultResponse importJobs(List<JobPostRequest> posts) {
        if (posts == null || posts.isEmpty()) {
            throw new InvalidRequestException("The import must contain at least one job post");
        }
        List<String> messages = new ArrayList<>();
        List<JobPostRequest> validPosts = new ArrayList<>();
        for (int index = 0; index < posts.size(); index++) {
            JobPostRequest post = posts.get(index);
            String problem = findValidationProblem(post);
            if (problem == null) {
                validPosts.add(post);
            } else {
                messages.add("Post #" + (index + 1) + " skipped (invalid): " + problem);
            }
        }

        DuplicateReportResponse report = duplicateDetector.check(
                validPosts, jobRepository.findAllActivityIds(), jobRepository.findAllPostUrls());
        report.duplicates().forEach(duplicate -> messages.add(
                "Post with activityId '" + duplicate.activityId() + "' skipped (duplicate): " + duplicate.reason()));

        List<JobPost> newPosts = duplicateDetector.uniquePosts(validPosts, report).stream()
                .map(request -> buildPost(new JobPost(), request))
                .toList();
        List<JobPostResponse> saved = jobRepository.saveAll(newPosts).stream()
                .map(EntityMapper::toResponse)
                .toList();

        return new ImportResultResponse(posts.size(), saved.size(), report.duplicates().size(),
                posts.size() - validPosts.size(), messages, saved);
    }

    /** Checks a list of posts for duplicates without saving anything. */
    @Transactional(readOnly = true)
    public DuplicateReportResponse checkDuplicates(List<JobPostRequest> posts) {
        if (posts == null || posts.isEmpty()) {
            throw new InvalidRequestException("The duplicate check needs at least one job post");
        }
        List<JobPostRequest> nonNullPosts = posts.stream().filter(post -> post != null).toList();
        return duplicateDetector.check(nonNullPosts, jobRepository.findAllActivityIds(),
                jobRepository.findAllPostUrls());
    }

    private JobPost getJob(Long id) {
        return jobRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job post", id));
    }

    private void failIfDuplicate(String activityId, String postUrl, Long excludedId) {
        boolean activityIdTaken = excludedId == null
                ? jobRepository.existsByActivityId(activityId)
                : jobRepository.existsByActivityIdAndIdNot(activityId, excludedId);
        if (activityIdTaken) {
            throw new DuplicateResourceException("A job post with activityId '" + activityId + "' already exists");
        }
        boolean urlTaken = excludedId == null
                ? jobRepository.existsByPostUrl(postUrl)
                : jobRepository.existsByPostUrlAndIdNot(postUrl, excludedId);
        if (urlTaken) {
            throw new DuplicateResourceException("A job post with the same post URL already exists: " + postUrl);
        }
    }

    /** Copies the request onto the entity; blank recruiter fields are filled in from the description. */
    private JobPost buildPost(JobPost post, JobPostRequest request) {
        RecruiterInfo extracted = recruiterExtractor.extract(request.description());
        post.setActivityId(request.activityId().trim());
        post.setPostUrl(UrlNormalizer.normalize(request.postUrl()));
        post.setTitle(request.title().trim());
        post.setLocation(request.location().trim());
        post.setDescription(request.description().trim());
        post.setPostedAt(resolvePostedAt(request));
        post.setRecruiterName(TextUtils.firstNonBlank(request.recruiterName(), extracted.name()));
        post.setRecruiterCompany(TextUtils.firstNonBlank(request.recruiterCompany(), extracted.company()));
        post.setRecruiterEmail(TextUtils.normalizeEmail(
                TextUtils.firstNonBlank(request.recruiterEmail(), extracted.primaryEmail())));
        post.setRecruiterLinkedInUrl(
                TextUtils.firstNonBlank(request.recruiterLinkedInUrl(), extracted.primaryLinkedInUrl()));
        return post;
    }

    private Instant resolvePostedAt(JobPostRequest request) {
        Instant now = clock.instant();
        if (request.postedAt() != null) {
            if (request.postedAt().isAfter(now.plus(FUTURE_TOLERANCE))) {
                throw new InvalidRequestException("postedAt cannot be in the future");
            }
            return request.postedAt();
        }
        if (request.postedHoursAgo() != null) {
            return now.minus(Duration.ofHours(request.postedHoursAgo()));
        }
        return now;
    }

    private String findValidationProblem(JobPostRequest post) {
        if (post == null) {
            return "the post is empty";
        }
        Set<ConstraintViolation<JobPostRequest>> violations = validator.validate(post);
        if (violations.isEmpty()) {
            return null;
        }
        return violations.stream()
                .map(violation -> violation.getMessage())
                .sorted()
                .collect(Collectors.joining("; "));
    }
}
