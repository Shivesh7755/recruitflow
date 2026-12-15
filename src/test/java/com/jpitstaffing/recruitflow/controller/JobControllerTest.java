package com.jpitstaffing.recruitflow.controller;

import com.jpitstaffing.recruitflow.dto.JobFilterCriteria;
import com.jpitstaffing.recruitflow.dto.JobFilterResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import com.jpitstaffing.recruitflow.service.JobSearchService;
import com.jpitstaffing.recruitflow.service.JobService;
import com.jpitstaffing.recruitflow.service.RecruiterService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobController.class)
class JobControllerTest {

    private static final String VALID_JSON = """
            {"activityId":"1001","postUrl":"https://www.linkedin.com/feed/update/1001","title":"Java Developer C2C",
             "location":"Dallas, TX","description":"C2C role","postedHoursAgo":2}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobService jobService;
    @MockitoBean
    private JobSearchService jobSearchService;
    @MockitoBean
    private RecruiterService recruiterService;

    private JobPostResponse sampleJob() {
        return new JobPostResponse(1L, "1001", "https://linkedin.com/feed/update/1001", "Java Developer C2C",
                "Dallas, TX", "C2C role", Instant.parse("2026-12-10T10:00:00Z"), null, null, null, null,
                Instant.parse("2026-12-10T10:00:00Z"));
    }

    @Test
    @DisplayName("POST /api/jobs with valid JSON returns 201")
    void createReturns201() throws Exception {
        when(jobService.create(any(JobPostRequest.class))).thenReturn(sampleJob());

        mockMvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activityId").value("1001"));
    }

    @Test
    @DisplayName("POST with a missing title and a bad URL returns 400 with field messages")
    void createWithInvalidFieldsReturns400() throws Exception {
        String invalidJson = """
                {"activityId":"1001","postUrl":"ftp://nope","title":"","location":"Dallas, TX","description":"x"}""";

        mockMvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@ == 'title: title is required')]").exists())
                .andExpect(jsonPath("$.details[?(@ == 'postUrl: postUrl must start with http:// or https://')]")
                        .exists());
        verifyNoInteractions(jobService);
    }

    @Test
    @DisplayName("POST of a duplicate post returns 409")
    void createDuplicateReturns409() throws Exception {
        when(jobService.create(any(JobPostRequest.class)))
                .thenThrow(new DuplicateResourceException("A job post with activityId '1001' already exists"));

        mockMvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A job post with activityId '1001' already exists"));
    }

    @Test
    @DisplayName("Import accepts a JSON array and returns the import summary")
    void importReturnsSummary() throws Exception {
        when(jobService.importJobs(any())).thenReturn(
                new com.jpitstaffing.recruitflow.dto.ImportResultResponse(1, 1, 0, 0, List.of(), List.of(sampleJob())));

        mockMvc.perform(post("/api/jobs/import").contentType(MediaType.APPLICATION_JSON)
                        .content("[" + VALID_JSON + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imported").value(1))
                .andExpect(jsonPath("$.importedJobs[0].activityId").value("1001"));
    }

    @Test
    @DisplayName("Import of an empty list is rejected with 400")
    void importEmptyListReturns400() throws Exception {
        when(jobService.importJobs(any())).thenThrow(new InvalidRequestException("The import must contain at least one job post"));

        mockMvc.perform(post("/api/jobs/import").contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The import must contain at least one job post"));
    }

    @Test
    @DisplayName("GET /api/jobs/filter passes role, location and hours to the service")
    void filterPassesCriteria() throws Exception {
        when(jobSearchService.filter(any(JobFilterCriteria.class))).thenReturn(
                new JobFilterResponse(5, 1, 24, List.of(sampleJob()), Map.of("EXCLUDED_KEYWORD", 3L)));

        mockMvc.perform(get("/api/jobs/filter").param("role", "java developer").param("location", "TX")
                        .param("hours", "48"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchedPosts").value(1))
                .andExpect(jsonPath("$.rejectedByReason.EXCLUDED_KEYWORD").value(3));

        ArgumentCaptor<JobFilterCriteria> captor = ArgumentCaptor.forClass(JobFilterCriteria.class);
        verify(jobSearchService).filter(captor.capture());
        assertEquals(new JobFilterCriteria("java developer", "TX", 48), captor.getValue());
    }

    @Test
    @DisplayName("A non-numeric hours parameter returns 400")
    void filterWithBadHoursReturns400() throws Exception {
        mockMvc.perform(get("/api/jobs/filter").param("hours", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'hours' has an invalid value: 'abc'"));
    }

    @Test
    @DisplayName("GET /api/jobs/{id}/recruiter returns the extracted recruiter details")
    void recruiterEndpointReturnsInfo() throws Exception {
        when(recruiterService.extractForJob(1L)).thenReturn(new RecruiterInfo("John Carter", "Nexa Tech Solutions Inc.",
                List.of("john.carter@nexatech-demo.com"), List.of("https://www.linkedin.com/in/john-carter-demo")));

        mockMvc.perform(get("/api/jobs/1/recruiter"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("John Carter"))
                .andExpect(jsonPath("$.emails[0]").value("john.carter@nexatech-demo.com"));
    }
}
