package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.JobFilterCriteria;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds relevant C2C opportunities. A post is relevant when ALL of these are true:
 * <ol>
 *   <li>it was posted inside the look-back window (default 24 hours),</li>
 *   <li>it mentions C2C / Corp-to-Corp,</li>
 *   <li>it does not contain an excluded keyword (W2, bench, sales, full-time ...),
 *       unless the keyword is negated as in "no W2",</li>
 *   <li>its location is in the United States,</li>
 *   <li>every word of the requested role appears in the title (when a role is given),</li>
 *   <li>it matches the extra location text (when one is given).</li>
 * </ol>
 * This class has no Spring dependency, so it can be unit-tested with a fixed {@link Clock}.
 */
public class JobFilter {

    public static final int MAX_HOURS_BACK = 720;

    private static final Pattern C2C =
            Pattern.compile("(?i)(?<![a-z0-9])c2c(?![a-z0-9])|(?<![a-z])corp[\\s-]*(?:to|2)[\\s-]*corp(?![a-z])");

    private final Clock clock;
    private final int defaultHoursBack;
    private final List<Pattern> excludedKeywordPatterns;
    private final UsLocationMatcher usLocationMatcher;

    public JobFilter(Clock clock, int defaultHoursBack, List<String> excludedKeywords,
                     UsLocationMatcher usLocationMatcher) {
        this.clock = clock;
        this.defaultHoursBack = checkHours(defaultHoursBack);
        this.usLocationMatcher = usLocationMatcher;
        this.excludedKeywordPatterns = excludedKeywords.stream()
                .map(TextUtils::trimToNull)
                .filter(keyword -> keyword != null)
                .map(keyword -> keyword.toLowerCase(Locale.ROOT))
                .distinct()
                .map(JobFilter::toExcludedKeywordPattern)
                .toList();
    }

    /** Returns the posts that pass every rule, newest first. */
    public List<JobPostResponse> filter(List<JobPostResponse> posts, JobFilterCriteria criteria) {
        Instant cutoff = cutoffFor(criteria);
        return posts.stream()
                .filter(post -> rejectionReason(post, criteria, cutoff).isEmpty())
                .sorted(Comparator.comparing(JobPostResponse::postedAt).reversed())
                .toList();
    }

    /** Counts rejected posts grouped by the rule that rejected them (sorted by reason name). */
    public Map<String, Long> countRejections(List<JobPostResponse> posts, JobFilterCriteria criteria) {
        Instant cutoff = cutoffFor(criteria);
        return posts.stream()
                .map(post -> rejectionReason(post, criteria, cutoff))
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(RejectionReason::name, TreeMap::new, Collectors.counting()));
    }

    /** The first rule the post fails, or empty when the post is relevant. */
    public Optional<RejectionReason> rejectionReason(JobPostResponse post, JobFilterCriteria criteria) {
        return rejectionReason(post, criteria, cutoffFor(criteria));
    }

    /** Validates the requested look-back window and applies the default when it is null. */
    public int resolveHours(Integer requestedHours) {
        return requestedHours == null ? defaultHoursBack : checkHours(requestedHours);
    }

    private Optional<RejectionReason> rejectionReason(JobPostResponse post, JobFilterCriteria criteria,
                                                      Instant cutoff) {
        if (post.postedAt() == null || post.postedAt().isBefore(cutoff)) {
            return Optional.of(RejectionReason.OUTSIDE_TIME_WINDOW);
        }
        String text = TextUtils.nullToEmpty(post.title()) + "\n" + TextUtils.nullToEmpty(post.description());
        if (!C2C.matcher(text).find()) {
            return Optional.of(RejectionReason.NOT_C2C);
        }
        if (containsExcludedKeyword(text)) {
            return Optional.of(RejectionReason.EXCLUDED_KEYWORD);
        }
        if (!usLocationMatcher.isUsLocation(post.location())) {
            return Optional.of(RejectionReason.NOT_US_LOCATION);
        }
        if (!titleContainsAllWords(post.title(), criteria.role())) {
            return Optional.of(RejectionReason.ROLE_MISMATCH);
        }
        if (!locationMatches(post.location(), criteria.location())) {
            return Optional.of(RejectionReason.LOCATION_MISMATCH);
        }
        return Optional.empty();
    }

    private Instant cutoffFor(JobFilterCriteria criteria) {
        return clock.instant().minus(Duration.ofHours(resolveHours(criteria.hours())));
    }

    private boolean containsExcludedKeyword(String text) {
        String lowerCaseText = text.toLowerCase(Locale.ROOT);
        return excludedKeywordPatterns.stream().anyMatch(pattern -> pattern.matcher(lowerCaseText).find());
    }

    private boolean titleContainsAllWords(String title, String role) {
        String cleanRole = TextUtils.trimToNull(role);
        if (cleanRole == null) {
            return true;
        }
        String lowerCaseTitle = TextUtils.nullToEmpty(title).toLowerCase(Locale.ROOT);
        return Arrays.stream(cleanRole.toLowerCase(Locale.ROOT).split("\\s+"))
                .allMatch(word -> containsWholeWord(lowerCaseTitle, word));
    }

    private boolean locationMatches(String jobLocation, String requestedLocation) {
        String cleanRequested = TextUtils.trimToNull(requestedLocation);
        if (cleanRequested == null) {
            return true;
        }
        String lowerCaseLocation = TextUtils.nullToEmpty(jobLocation).toLowerCase(Locale.ROOT);
        return usLocationMatcher.aliasesFor(cleanRequested).stream()
                .anyMatch(alias -> containsWholeWord(lowerCaseLocation, alias));
    }

    private static boolean containsWholeWord(String lowerCaseText, String lowerCaseWord) {
        Pattern pattern = Pattern.compile(
                "(?<![\\p{L}\\d])" + Pattern.quote(lowerCaseWord) + "(?![\\p{L}\\d])");
        return pattern.matcher(lowerCaseText).find();
    }

    /** "w2" matches as a whole word, but not when it follows "no " or "not " (e.g. "C2C only, no W2"). */
    private static Pattern toExcludedKeywordPattern(String lowerCaseKeyword) {
        return Pattern.compile("(?<!\\bno\\s)(?<!\\bnot\\s)(?<![\\w-])"
                + Pattern.quote(lowerCaseKeyword) + "(?![\\w-])");
    }

    private static int checkHours(int hours) {
        if (hours < 1 || hours > MAX_HOURS_BACK) {
            throw new InvalidRequestException("hours must be between 1 and " + MAX_HOURS_BACK);
        }
        return hours;
    }
}
