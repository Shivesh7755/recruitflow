package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.EmailDraftResponse;
import com.jpitstaffing.recruitflow.dto.OutreachRequest;
import com.jpitstaffing.recruitflow.entity.Candidate;
import com.jpitstaffing.recruitflow.entity.JobPost;
import com.jpitstaffing.recruitflow.entity.OutreachLog;
import com.jpitstaffing.recruitflow.exception.DuplicateResourceException;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import com.jpitstaffing.recruitflow.exception.ResourceNotFoundException;
import com.jpitstaffing.recruitflow.repository.CandidateRepository;
import com.jpitstaffing.recruitflow.repository.JobPostRepository;
import com.jpitstaffing.recruitflow.repository.OutreachLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutreachServiceTest {

    @Mock
    private CandidateRepository candidateRepository;
    @Mock
    private JobPostRepository jobRepository;
    @Mock
    private OutreachLogRepository outreachLogRepository;

    private OutreachService outreachService;

    @BeforeEach
    void setUp() {
        OutreachSignature signature = new OutreachSignature("Alex Morgan", "JP IT Staffing LLC");
        outreachService = new OutreachService(candidateRepository, jobRepository, outreachLogRepository,
                List.of(new IntroductionTemplate(signature), new FollowUpTemplate(signature)));
    }

    private Candidate candidate() {
        Candidate candidate = new Candidate();
        candidate.setFullName("Priya Sharma");
        candidate.setEmail("priya@example.com");
        candidate.setPrimaryRole("Java Developer");
        candidate.setYearsOfExperience(6);
        candidate.setSkills(Set.of("Java"));
        return candidate;
    }

    private JobPost job(String recruiterEmail) {
        JobPost job = new JobPost();
        job.setTitle("Java Developer (C2C)");
        job.setLocation("Dallas, TX");
        job.setRecruiterName("John Carter");
        job.setRecruiterEmail(recruiterEmail);
        return job;
    }

    @Test
    @DisplayName("A draft uses the default INTRODUCTION template and is addressed to the recruiter")
    void draftUsesDefaultTemplate() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(2L)).thenReturn(Optional.of(job("john@nexatech-demo.com")));

        EmailDraftResponse draft = outreachService.createDraft(new OutreachRequest(1L, 2L, null));

        assertEquals("INTRODUCTION", draft.templateType());
        assertEquals("john@nexatech-demo.com", draft.to());
        assertEquals("DRAFT", draft.status());
        assertTrue(draft.body().contains("Priya Sharma"));
        verify(outreachLogRepository, never()).save(any(OutreachLog.class));
    }

    @Test
    @DisplayName("The template type is case-insensitive and FOLLOW_UP is available")
    void draftSupportsFollowUpTemplate() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(2L)).thenReturn(Optional.of(job("john@nexatech-demo.com")));

        EmailDraftResponse draft = outreachService.createDraft(new OutreachRequest(1L, 2L, "follow_up"));

        assertEquals("FOLLOW_UP", draft.templateType());
    }

    @Test
    @DisplayName("An unknown template type is rejected and the message lists the valid ones")
    void unknownTemplateIsRejected() {
        InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                () -> outreachService.createDraft(new OutreachRequest(1L, 2L, "SPAM")));

        assertTrue(exception.getMessage().contains("INTRODUCTION, FOLLOW_UP"));
    }

    @Test
    @DisplayName("A missing candidate or job gives ResourceNotFoundException")
    void missingCandidateOrJobIsReported() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> outreachService.createDraft(new OutreachRequest(1L, 2L, null)));

        when(candidateRepository.findById(3L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(4L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> outreachService.createDraft(new OutreachRequest(3L, 4L, null)));
    }

    @Test
    @DisplayName("A job without a recruiter e-mail cannot be used for outreach")
    void jobWithoutRecruiterEmailIsRejected() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(2L)).thenReturn(Optional.of(job(null)));

        InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                () -> outreachService.createDraft(new OutreachRequest(1L, 2L, null)));

        assertTrue(exception.getMessage().contains("no recruiter e-mail"));
    }

    @Test
    @DisplayName("Simulated send stores the e-mail in the log with status SIMULATED_SENT")
    void simulateSendSavesLog() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(2L)).thenReturn(Optional.of(job("john@nexatech-demo.com")));
        when(outreachLogRepository.existsByCandidateIdAndJobId(any(), any())).thenReturn(false);
        when(outreachLogRepository.save(any(OutreachLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailDraftResponse sent = outreachService.simulateSend(new OutreachRequest(1L, 2L, "INTRODUCTION"));

        assertEquals("SIMULATED_SENT", sent.status());
        assertEquals("john@nexatech-demo.com", sent.to());
        assertTrue(sent.note().contains("no real e-mail"));
    }

    @Test
    @DisplayName("The same candidate cannot be submitted to the same job twice")
    void simulateSendRejectsRepeatSubmission() {
        when(candidateRepository.findById(1L)).thenReturn(Optional.of(candidate()));
        when(jobRepository.findById(2L)).thenReturn(Optional.of(job("john@nexatech-demo.com")));
        when(outreachLogRepository.existsByCandidateIdAndJobId(any(), any())).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> outreachService.simulateSend(new OutreachRequest(1L, 2L, null)));
        verify(outreachLogRepository, never()).save(any(OutreachLog.class));
    }
}
