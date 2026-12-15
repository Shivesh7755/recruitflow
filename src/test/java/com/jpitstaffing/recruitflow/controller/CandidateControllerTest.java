package com.jpitstaffing.recruitflow.controller;

import com.jpitstaffing.recruitflow.dto.CandidateRequest;
import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.service.CandidateService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CandidateController.class)
class CandidateControllerTest {

    private static final String VALID_JSON = """
            {"fullName":"Priya Sharma","email":"priya@example.com","primaryRole":"Java Developer",
             "yearsOfExperience":6,"skills":["Java","Spring Boot"]}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CandidateService candidateService;

    private CandidateResponse sampleResponse() {
        return new CandidateResponse(1L, "Priya Sharma", "priya@example.com", null, "Java Developer", 6, null, null,
                Set.of("Java", "Spring Boot"), Instant.parse("2026-12-10T10:00:00Z"));
    }

    @Test
    @DisplayName("POST /api/candidates with valid JSON returns 201 and a Location header")
    void createReturns201() throws Exception {
        when(candidateService.create(any(CandidateRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/candidates/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Priya Sharma"));
    }

    @Test
    @DisplayName("POST with invalid fields returns 400 listing every problem")
    void createWithInvalidFieldsReturns400() throws Exception {
        String invalidJson = """
                {"fullName":"","email":"not-an-email","primaryRole":"Java Developer","yearsOfExperience":-2}""";

        mockMvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details[?(@ == 'fullName: fullName is required')]").exists())
                .andExpect(jsonPath("$.details[?(@ == 'email: email must be a valid e-mail address')]").exists())
                .andExpect(jsonPath("$.details[?(@ == 'yearsOfExperience: yearsOfExperience cannot be negative')]")
                        .exists());
        verifyNoInteractions(candidateService);
    }

    @Test
    @DisplayName("POST with malformed JSON or an unknown field returns 400")
    void createWithBadJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON.replace("\"fullName\"", "\"fullname\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST with an existing e-mail returns 409")
    void createDuplicateReturns409() throws Exception {
        when(candidateService.create(any(CandidateRequest.class)))
                .thenThrow(new DuplicateResourceException("A candidate with email 'priya@example.com' already exists"));

        mockMvc.perform(post("/api/candidates").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("A candidate with email 'priya@example.com' already exists"));
    }

    @Test
    @DisplayName("GET /api/candidates returns the list")
    void findAllReturnsList() throws Exception {
        when(candidateService.findAll()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/candidates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("priya@example.com"));
    }

    @Test
    @DisplayName("GET of a missing candidate returns 404 in the standard error format")
    void findMissingReturns404() throws Exception {
        when(candidateService.findById(99L)).thenThrow(new ResourceNotFoundException("Candidate", 99L));

        mockMvc.perform(get("/api/candidates/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Candidate with id 99 was not found"))
                .andExpect(jsonPath("$.path").value("/api/candidates/99"));
    }

    @Test
    @DisplayName("A non-numeric ID returns 400")
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/candidates/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT returns the updated candidate")
    void updateReturns200() throws Exception {
        when(candidateService.update(eq(1L), any(CandidateRequest.class))).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/candidates/1").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("DELETE returns 204, and 404 when the candidate does not exist")
    void deleteReturns204Or404() throws Exception {
        mockMvc.perform(delete("/api/candidates/1")).andExpect(status().isNoContent());

        doThrow(new ResourceNotFoundException("Candidate", 5L)).when(candidateService).delete(5L);
        mockMvc.perform(delete("/api/candidates/5")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("An unsupported HTTP method returns 405 instead of a 500")
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(delete("/api/candidates"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
