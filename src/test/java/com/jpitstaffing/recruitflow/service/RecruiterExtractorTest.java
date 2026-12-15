package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.RecruiterInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RecruiterExtractorTest {

    private final RecruiterExtractor extractor = new RecruiterExtractor();

    private static final String FULL_POST = """
            Hiring: Java Spring Boot Developer (C2C) - Dallas, TX
            Hi Folks, we have an urgent requirement. Please share resumes.
            Recruiter: John Carter
            Company: Nexa Tech Solutions Inc.
            Email: john.carter@nexatech-demo.com | Alternate: hr@nexatech-demo.com
            Connect with me: https://www.linkedin.com/in/john-carter-123/
            """;

    @Test
    @DisplayName("Extracts name, company, e-mails and LinkedIn URL from a typical post")
    void extractsAllFieldsFromTypicalPost() {
        RecruiterInfo info = extractor.extract(FULL_POST);

        assertEquals("John Carter", info.name());
        assertEquals("Nexa Tech Solutions Inc.", info.company());
        assertEquals(List.of("john.carter@nexatech-demo.com", "hr@nexatech-demo.com"), info.emails());
        assertEquals(List.of("https://www.linkedin.com/in/john-carter-123"), info.linkedInUrls());
        assertEquals("john.carter@nexatech-demo.com", info.primaryEmail());
    }

    @Test
    @DisplayName("E-mails are lower-cased and de-duplicated; the e-mail matching the name comes first")
    void emailsAreDeduplicatedAndPrioritised() {
        String text = "Contact: Sara Lee\nWrite to HR@Acme-Demo.com or sara.lee@acme-demo.com or SARA.LEE@acme-demo.com.";

        RecruiterInfo info = extractor.extract(text);

        assertEquals(List.of("sara.lee@acme-demo.com", "hr@acme-demo.com"), info.emails());
    }

    @Test
    @DisplayName("LinkedIn URLs without a scheme or with a country sub-domain are normalised")
    void linkedInUrlsAreNormalised() {
        RecruiterInfo info = extractor.extract(
                "Profile: linkedin.com/in/amy-w and also in.linkedin.com/in/amy-w/ plus http://www.linkedin.com/in/bob_k");

        assertEquals(List.of("https://www.linkedin.com/in/amy-w", "https://www.linkedin.com/in/bob_k"),
                info.linkedInUrls());
    }

    @Test
    @DisplayName("Name is found after an introduction phrase")
    void nameFromIntroduction() {
        RecruiterInfo info = extractor.extract("Hi all, my name is Maria Gomez and I am hiring a Java engineer.");

        assertEquals("Maria Gomez", info.name());
    }

    @Test
    @DisplayName("Name is found after a sign-off")
    void nameFromSignOff() {
        RecruiterInfo info = extractor.extract("Please send resumes.\n\nBest Regards,\nDavid Miller\nAcme Staffing LLC");

        assertEquals("David Miller", info.name());
        assertEquals("Acme Staffing LLC", info.company());
    }

    @Test
    @DisplayName("Name falls back to the e-mail address when the text has no label")
    void nameFromEmailAddress() {
        RecruiterInfo info = extractor.extract("Java role, C2C. Send resumes to kevin.brown@bluepeak-demo.com");

        assertEquals("Kevin Brown", info.name());
        assertEquals("Bluepeak Demo", info.company());
    }

    @Test
    @DisplayName("Job phrases such as 'Java Developers' are not mistaken for a person's name")
    void jobPhrasesAreNotNames() {
        RecruiterInfo info = extractor.extract("Reach out to: Java Developers with Spring experience.");

        assertNull(info.name());
    }

    @Test
    @DisplayName("Free e-mail providers do not become the company name")
    void freeEmailDomainIsIgnoredForCompany() {
        RecruiterInfo info = extractor.extract("Send resumes to recruiter123@gmail.com");

        assertNull(info.company());
        assertNull(info.name());
        assertEquals(List.of("recruiter123@gmail.com"), info.emails());
    }

    @Test
    @DisplayName("Company is found from a phrase ending in a company suffix")
    void companyFromSuffixPhrase() {
        RecruiterInfo info = extractor.extract("We at Bright Path Technologies are looking for a Java developer.");

        assertEquals("Bright Path Technologies", info.company());
    }

    @Test
    @DisplayName("Text without recruiter details gives empty results, not errors")
    void emptyAndNullTextGiveEmptyResults() {
        RecruiterInfo nothing = extractor.extract("Looking for a java developer for a contract role.");
        RecruiterInfo fromNull = extractor.extract(null);

        assertNull(nothing.name());
        assertNull(nothing.company());
        assertEquals(List.of(), nothing.emails());
        assertEquals(List.of(), fromNull.linkedInUrls());
        assertNull(fromNull.primaryEmail());
        assertNull(fromNull.primaryLinkedInUrl());
    }
}
