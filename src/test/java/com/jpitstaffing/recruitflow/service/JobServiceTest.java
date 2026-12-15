package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.DuplicateReportResponse;
import com.jpitstaffing.recruitflow.dto.ImportResultResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.entity.JobPost;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobPostRepository jobRepository;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        jobService = new JobService(jobRepository, new RecruiterExtractor(), new DuplicateDetector(), validator,
                Clock.fixed(TestData.NOW, ZoneOffset.UTC));
    }

    private JobPostRequest request(String activityId, String url) {
        return new JobPostRequest(activityId, url, "Java Developer (C2C)", "Dallas, TX",
                "C2C role.\nRecruiter: John Carter\nCompany: Nexa Tech Solutions Inc.\nEmail: john.carter@nexatech-demo.com",
                null, 3, null, null, null, null);
    }

    @Test
    @DisplayName("Creating a job normalises the URL, resolves postedHoursAgo and extracts recruiter details")
    void createBuildsCompleteJob() {
        when(jobRepository.existsByActivityId("1001")).thenReturn(false);
        when(jobRepository.existsByPostUrl("https://linkedin.com/posts/1001")).thenReturn(false);
        when(jobRepository.save(any(JobPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobPostResponse response = jobService.create(request("1001", "http://www.LinkedIn.com/posts/1001/?utm=x"));

        assertEquals("https://linkedin.com/posts/1001", response.postUrl());
        assertEquals(TestData.NOW.minusSeconds(3 * 3600), response.postedAt());
        assertEquals("John Carter", response.recruiterName());
        assertEquals("Nexa Tech Solutions Inc.", response.recruiterCompany());
        assertEquals("john.carter@nexatech-demo.com", response.recruiterEmail());
    }

    @Test
    @DisplayName("Values given explicitly in the request win over extracted recruiter details")
    void explicitRecruiterFieldsOverrideExtraction() {
        JobPostRequest request = new JobPostRequest("1002", "https://linkedin.com/posts/1002", "Java Developer",
                "Dallas, TX", "C2C role.\nRecruiter: John Carter", null, null, "Jane Roe", null,
                "Jane.Roe@Example.com", null);
        when(jobRepository.save(any(JobPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobPostResponse response = jobService.create(request);

        assertEquals("Jane Roe", response.recruiterName());
        assertEquals("jane.roe@example.com", response.recruiterEmail());
        assertEquals(TestData.NOW, response.postedAt());
    }

    @Test
    @DisplayName("A duplicate activity ID is rejected with DuplicateResourceException")
    void createRejectsDuplicateActivityId() {
        when(jobRepository.existsByActivityId("1001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> jobService.create(request("1001", "https://linkedin.com/posts/1001")));
        verify(jobRepository, never()).save(any(JobPost.class));
    }

    @Test
    @DisplayName("A duplicate post URL (even written differently) is rejected")
    void createRejectsDuplicatePostUrl() {
        when(jobRepository.existsByActivityId("1003")).thenReturn(false);
        when(jobRepository.existsByPostUrl("https://linkedin.com/posts/abc")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> jobService.create(request("1003", "HTTP://www.linkedin.com/posts/abc/?x=1")));
        verify(jobRepository, never()).save(any(JobPost.class));
    }

    @Test
    @DisplayName("A postedAt far in the future is rejected")
    void createRejectsFuturePostedAt() {
        JobPostRequest future = new JobPostRequest("1004", "https://linkedin.com/posts/1004", "Java Developer",
                "Dallas, TX", "C2C role.", TestData.NOW.plusSeconds(86400), null, null, null, null, null);

        assertThrows(InvalidRequestException.class, () -> jobService.create(future));
    }

    @Test
    @DisplayName("Missing jobs give ResourceNotFoundException for read, update and delete")
    void missingJobIsReported() {
        when(jobRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> jobService.findById(77L));
        assertThrows(ResourceNotFoundException.class,
                () -> jobService.update(77L, request("1005", "https://linkedin.com/posts/1005")));
        assertThrows(ResourceNotFoundException.class, () -> jobService.delete(77L));
    }

    @Test
    @DisplayName("Updating a job to the activity ID of another job is rejected before anything changes")
    void updateRejectsDuplicateOfAnotherJob() {
        JobPost existing = new JobPost();
        existing.setTitle("Original title");
        when(jobRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(jobRepository.existsByActivityIdAndIdNot("1001", 5L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> jobService.update(5L, request("1001", "https://linkedin.com/posts/1001")));
        assertEquals("Original title", existing.getTitle());
    }

    @Test
    @DisplayName("Import saves new posts and skips invalid posts and duplicates, reporting each")
    void importSkipsInvalidAndDuplicatePosts() {
        JobPostRequest fresh = request("2001", "https://linkedin.com/posts/2001");
        JobPostRequest alreadyStored = request("2002", "https://linkedin.com/posts/2002");
        JobPostRequest repeatedInBatch = request("2001", "https://linkedin.com/posts/other");
        JobPostRequest invalid = new JobPostRequest("2003", "not-a-url", "", "Dallas, TX", "C2C role.",
                null, null, null, null, null, null);
        when(jobRepository.findAllActivityIds()).thenReturn(Set.of("2002"));
        when(jobRepository.findAllPostUrls()).thenReturn(Set.of());
        when(jobRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        ImportResultResponse result = jobService.importJobs(List.of(fresh, alreadyStored, repeatedInBatch, invalid));

        assertEquals(4, result.received());
        assertEquals(1, result.imported());
        assertEquals(2, result.duplicatesSkipped());
        assertEquals(1, result.invalidSkipped());
        assertEquals("2001", result.importedJobs().get(0).activityId());
        assertTrue(result.messages().stream().anyMatch(message -> message.contains("Post #4 skipped (invalid)")));
        assertTrue(result.messages().stream().anyMatch(message -> message.contains("ACTIVITY_ID_ALREADY_IN_DATABASE")));
    }

    @Test
    @DisplayName("An empty import is rejected")
    void importRejectsEmptyList() {
        assertThrows(InvalidRequestException.class, () -> jobService.importJobs(List.of()));
        assertThrows(InvalidRequestException.class, () -> jobService.importJobs(null));
    }

    @Test
    @DisplayName("Duplicate check reports duplicates against the database without saving")
    void checkDuplicatesDoesNotSave() {
        when(jobRepository.findAllActivityIds()).thenReturn(Set.of("3001"));
        when(jobRepository.findAllPostUrls()).thenReturn(Set.of());

        DuplicateReportResponse report = jobService.checkDuplicates(List.of(
                request("3001", "https://linkedin.com/posts/3001"),
                request("3002", "https://linkedin.com/posts/3002")));

        assertEquals(1, report.duplicates().size());
        assertEquals(1, report.uniqueCount());
        verify(jobRepository, never()).saveAll(anyList());
    }
}
