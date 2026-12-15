package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.CandidateResponse;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutreachTemplateTest {

    private final OutreachSignature signature = new OutreachSignature("Alex Morgan", "JP IT Staffing LLC");
    private final CandidateResponse candidate = TestData.candidate();
    private final JobPostResponse job = TestData.jobWithRecruiter("John Carter", "john@nexatech-demo.com");

    @Test
    void introductionEmailUsesCandidateAndJobDetails() {
        OutreachTemplate template = new IntroductionTemplate(signature);

        String subject = template.subject(candidate, job);
        String body = template.body(candidate, job);

        assertEquals("C2C Submission: Java Developer for Java Developer (C2C)", subject);
        assertTrue(body.startsWith("Hello John Carter,"));
        assertTrue(body.contains("Priya Sharma"));
        assertTrue(body.contains("6 years"));
        assertTrue(body.contains("Java, Spring Boot, MySQL"));
        assertTrue(body.contains("Dallas, TX"));
        assertTrue(body.contains("H1B"));
        assertTrue(body.endsWith("Alex Morgan\nJP IT Staffing LLC"));
    }

    @Test
    void greetingFallsBackWhenRecruiterNameIsUnknown() {
        JobPostResponse anonymousJob = TestData.jobWithRecruiter(null, "hr@nexatech-demo.com");

        String body = new IntroductionTemplate(signature).body(candidate, anonymousJob);

        assertTrue(body.startsWith("Hello Hiring Team,"));
    }

    @Test
    void differentTemplatesGiveDifferentEmailsThroughTheSameInterface() {
        List<OutreachTemplate> templates = List.of(new IntroductionTemplate(signature), new FollowUpTemplate(signature));

        List<String> subjects = templates.stream().map(t -> t.subject(candidate, job)).toList();
        List<String> types = templates.stream().map(OutreachTemplate::type).toList();

        assertEquals(List.of("INTRODUCTION", "FOLLOW_UP"), types);
        assertFalse(subjects.get(0).equals(subjects.get(1)));
        assertTrue(templates.get(1).body(candidate, job).contains("following up"));
    }

    @Test
    void missingOptionalCandidateFieldsAreLeftOut() {
        CandidateResponse minimal = new CandidateResponse(1L, "Sam Roe", "sam@example.com", null, "QA Engineer", 2,
                null, null, null, TestData.NOW);

        String body = new FollowUpTemplate(signature).body(minimal, job);

        assertTrue(body.contains("Key skills: Not specified"));
        assertFalse(body.contains("Work authorization"));
        assertFalse(body.contains("Location:"));
    }
}
