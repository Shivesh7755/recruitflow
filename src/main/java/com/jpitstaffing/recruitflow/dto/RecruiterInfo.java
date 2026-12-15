package com.jpitstaffing.recruitflow.dto;

import java.util.List;

/**
 * Recruiter details found in a job description. {@code name} and {@code company} are null when nothing reliable
 * was found. The lists are never null.
 */
public record RecruiterInfo(String name, String company, List<String> emails, List<String> linkedInUrls) {

    /** The most likely contact e-mail, or null when the text contains none. */
    public String primaryEmail() {
        return emails.isEmpty() ? null : emails.get(0);
    }

    /** The first LinkedIn profile URL, or null when the text contains none. */
    public String primaryLinkedInUrl() {
        return linkedInUrls.isEmpty() ? null : linkedInUrls.get(0);
    }
}
