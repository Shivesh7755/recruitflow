package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.RecruiterInfo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts recruiter details from a job description using regular expressions and a few simple rules.
 * <ul>
 *   <li>E-mails and LinkedIn profile URLs: regex matches, de-duplicated, order of appearance.</li>
 *   <li>Name: after a label such as "Recruiter:", an introduction such as "My name is ...", or a sign-off such as
 *       "Regards,". If none is found, the name is derived from an e-mail like john.carter@company.com.</li>
 *   <li>Company: after a label such as "Company:", else a phrase ending in Inc/LLC/Technologies/..., else the domain
 *       of a non-free e-mail address.</li>
 * </ul>
 * This is rule-based, so it is a best effort and can miss unusual layouts.
 */
public class RecruiterExtractor {

    private static final Pattern EMAIL = Pattern.compile(
            "[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    private static final Pattern LINKEDIN = Pattern.compile(
            "(?i)(?:https?://)?(?:[a-z]{2,3}\\.)?linkedin\\.com/in/[A-Za-z0-9_%-]{1,100}/?");

    private static final String PERSON_NAME = "([A-Z][a-z]+(?:[ \\t]+[A-Z][a-z]+){1,2})";

    /** Name patterns, strongest first. */
    private static final List<Pattern> NAME_PATTERNS = List.of(
            Pattern.compile("(?i:recruiter(?: name)?|contact(?: person)?|posted by|name|reach out to)"
                    + "[ \\t]*[:\\-][ \\t]*" + PERSON_NAME),
            Pattern.compile("(?i:my name is|this is|i am|i'm)[ \\t]+" + PERSON_NAME),
            Pattern.compile("(?i:regards|thanks|thank you|sincerely|cheers|best)[ \\t]*[,.]?[ \\t]*\\r?\\n?[ \\t]*"
                    + PERSON_NAME));

    /** Words that make a capitalised phrase NOT a person's name, e.g. "Java Developer". */
    private static final Set<String> NOT_NAME_WORDS = Set.of(
            "java", "developer", "developers", "engineer", "engineers", "senior", "junior", "lead", "team",
            "hiring", "email", "phone", "resume", "resumes", "please", "regards", "thanks", "linkedin",
            "recruiter", "recruiting", "manager", "consultant", "consultants", "position", "role", "job",
            "contract", "client", "company", "spring", "boot", "full", "stack", "backend", "remote", "us", "usa");

    private static final Pattern LABELLED_COMPANY = Pattern.compile(
            "(?i:company|organization|organisation|firm|agency)(?: name)?[ \\t]*[:\\-][ \\t]*"
                    + "([A-Z][A-Za-z0-9&.,' -]{1,60}?)[ \\t]*(?:\\r?\\n|\\||;|$)",
            Pattern.MULTILINE);

    private static final Pattern COMPANY_WITH_SUFFIX = Pattern.compile(
            "((?:[A-Z][A-Za-z0-9&]*[ \\t]+){0,3}[A-Z][A-Za-z0-9&]*[ \\t]+"
                    + "(?:Inc\\.?|LLC|L\\.L\\.C\\.|Corp\\.?|Corporation|Technologies|Technology|Solutions|Systems"
                    + "|Consulting|Staffing|Group|Services|Software))(?![A-Za-z])");

    private static final Set<String> FREE_EMAIL_DOMAINS = Set.of(
            "gmail.com", "yahoo.com", "outlook.com", "hotmail.com", "aol.com", "icloud.com", "live.com",
            "protonmail.com", "msn.com");

    public RecruiterInfo extract(String text) {
        String content = TextUtils.nullToEmpty(text);
        List<String> linkedInUrls = findLinkedInUrls(content);
        List<String> emails = findEmails(content);

        String name = findName(content);
        if (name == null) {
            name = nameFromEmails(emails);
        }
        String company = findCompany(content);
        if (company == null) {
            company = companyFromEmails(emails);
        }
        return new RecruiterInfo(name, company, sortByNameMatch(emails, name), linkedInUrls);
    }

    private List<String> findEmails(String text) {
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = EMAIL.matcher(text);
        while (matcher.find()) {
            String email = matcher.group().toLowerCase(Locale.ROOT);
            if (email.length() <= 180) {
                found.add(email);
            }
        }
        return new ArrayList<>(found);
    }

    private List<String> findLinkedInUrls(String text) {
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = LINKEDIN.matcher(text);
        while (matcher.find()) {
            found.add(normalizeLinkedInUrl(matcher.group()));
        }
        return new ArrayList<>(found);
    }

    private String normalizeLinkedInUrl(String rawUrl) {
        String url = rawUrl.toLowerCase(Locale.ROOT);
        url = url.replaceFirst("^https?://", "");
        url = url.replaceFirst("^[a-z]{2,3}\\.linkedin\\.com", "www.linkedin.com");
        url = url.replaceFirst("^linkedin\\.com", "www.linkedin.com");
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return "https://" + url;
    }

    private String findName(String text) {
        for (Pattern pattern : NAME_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                String candidate = matcher.group(1).replaceAll("\\s+", " ").trim();
                if (looksLikePersonName(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private boolean looksLikePersonName(String candidate) {
        for (String word : candidate.split(" ")) {
            if (NOT_NAME_WORDS.contains(word.toLowerCase(Locale.ROOT))) {
                return false;
            }
        }
        return true;
    }

    /** john.carter@acme.com -> "John Carter". Needs at least two alphabetic parts in the local name. */
    private String nameFromEmails(List<String> emails) {
        for (String email : emails) {
            String localPart = email.substring(0, email.indexOf('@'));
            String[] parts = localPart.split("[._-]");
            boolean allWords = parts.length >= 2 && parts.length <= 3
                    && java.util.Arrays.stream(parts).allMatch(part -> part.matches("[a-z]{2,}"));
            if (allWords && looksLikePersonName(toTitleCase(parts))) {
                return toTitleCase(parts);
            }
        }
        return null;
    }

    private String toTitleCase(String[] parts) {
        List<String> words = new ArrayList<>();
        for (String part : parts) {
            words.add(Character.toUpperCase(part.charAt(0)) + part.substring(1));
        }
        return String.join(" ", words);
    }

    private String findCompany(String text) {
        Matcher labelled = LABELLED_COMPANY.matcher(text);
        if (labelled.find()) {
            return cleanCompany(labelled.group(1));
        }
        Matcher withSuffix = COMPANY_WITH_SUFFIX.matcher(text);
        if (withSuffix.find()) {
            return cleanCompany(withSuffix.group(1));
        }
        return null;
    }

    private String cleanCompany(String raw) {
        String cleaned = raw.replaceAll("\\s+", " ").trim();
        cleaned = cleaned.replaceAll("[,;:\\- ]+$", "");
        return cleaned.length() > 120 ? cleaned.substring(0, 120) : cleaned;
    }

    /** john@nexa-tech.com -> "Nexa Tech"; free mail providers such as gmail.com are ignored. */
    private String companyFromEmails(List<String> emails) {
        for (String email : emails) {
            String domain = email.substring(email.indexOf('@') + 1);
            if (FREE_EMAIL_DOMAINS.contains(domain)) {
                continue;
            }
            String[] labels = domain.split("\\.");
            String mainLabel = labels.length >= 2 ? labels[labels.length - 2] : labels[0];
            String[] words = mainLabel.split("-");
            return toTitleCase(words);
        }
        return null;
    }

    /** Puts the e-mail that looks like it belongs to the recruiter first (stable sort keeps the other order). */
    private List<String> sortByNameMatch(List<String> emails, String name) {
        if (name == null) {
            return emails;
        }
        String firstName = name.split(" ")[0].toLowerCase(Locale.ROOT);
        List<String> sorted = new ArrayList<>(emails);
        sorted.sort(Comparator.comparing((String email) -> !email.startsWith(firstName)));
        return sorted;
    }
}
