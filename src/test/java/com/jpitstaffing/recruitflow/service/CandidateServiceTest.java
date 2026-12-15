package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateRequest;
import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.entity.Candidate;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.CandidateRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private CandidateService candidateService;

    private CandidateRequest validRequest() {
        return new CandidateRequest("  Priya Sharma ", " Priya.Sharma@Example.com ", "+1-555-0101", "Java Developer",
                6, "H1B", "Dallas, TX", new LinkedHashSet<>(List.of("Java", " java ", "Spring Boot", "  ")));
    }

    @Test
    @DisplayName("Creating a candidate trims text, lower-cases the e-mail and removes duplicate skills")
    void createSavesCleanedCandidate() {
        when(candidateRepository.existsByEmail("priya.sharma@example.com")).thenReturn(false);
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CandidateResponse response = candidateService.create(validRequest());

        assertEquals("Priya Sharma", response.fullName());
        assertEquals("priya.sharma@example.com", response.email());
        assertEquals(Set.of("Java", "Spring Boot"), response.skills());
    }

    @Test
    @DisplayName("Creating a candidate with an existing e-mail is rejected and nothing is saved")
    void createRejectsDuplicateEmail() {
        when(candidateRepository.existsByEmail("priya.sharma@example.com")).thenReturn(true);

        DuplicateResourceException exception = assertThrows(DuplicateResourceException.class,
                () -> candidateService.create(validRequest()));

        assertEquals("A candidate with email 'priya.sharma@example.com' already exists", exception.getMessage());
        verify(candidateRepository, never()).save(any(Candidate.class));
    }

    @Test
    @DisplayName("Finding a missing candidate throws ResourceNotFoundException")
    void findByIdThrowsWhenMissing() {
        when(candidateRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> candidateService.findById(99L));

        assertEquals("Candidate with id 99 was not found", exception.getMessage());
    }

    @Test
    @DisplayName("Updating a missing candidate throws ResourceNotFoundException")
    void updateThrowsWhenMissing() {
        when(candidateRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> candidateService.update(5L, validRequest()));
        verify(candidateRepository, never()).save(any(Candidate.class));
    }

    @Test
    @DisplayName("Updating to an e-mail used by another candidate is rejected")
    void updateRejectsEmailOfAnotherCandidate() {
        when(candidateRepository.findById(5L)).thenReturn(Optional.of(new Candidate()));
        when(candidateRepository.existsByEmailAndIdNot("priya.sharma@example.com", 5L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> candidateService.update(5L, validRequest()));
        verify(candidateRepository, never()).save(any(Candidate.class));
    }

    @Test
    @DisplayName("Updating an existing candidate changes its fields")
    void updateChangesFields() {
        Candidate existing = new Candidate();
        existing.setFullName("Old Name");
        when(candidateRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(candidateRepository.existsByEmailAndIdNot("priya.sharma@example.com", 5L)).thenReturn(false);
        when(candidateRepository.save(existing)).thenReturn(existing);

        CandidateResponse response = candidateService.update(5L, validRequest());

        assertEquals("Priya Sharma", response.fullName());
        assertEquals(6, response.yearsOfExperience());
    }

    @Test
    @DisplayName("Deleting a missing candidate throws ResourceNotFoundException; an existing one is deleted")
    void deleteChecksExistence() {
        when(candidateRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> candidateService.delete(9L));

        Candidate existing = new Candidate();
        when(candidateRepository.findById(10L)).thenReturn(Optional.of(existing));
        candidateService.delete(10L);
        verify(candidateRepository).delete(existing);
    }
}
