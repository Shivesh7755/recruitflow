package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.JobFilterCriteria;
import com.jpitstaffing.recruitflow.dto.JobPostResponse;
import com.jpitstaffing.recruitflow.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobFilterTest {

    private static final JobFilterCriteria DEFAULT_CRITERIA = new JobFilterCriteria(null, null, null);

    private JobFilter jobFilter;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(TestData.NOW, ZoneOffset.UTC);
        jobFilter = new JobFilter(fixedClock, 24,
                List.of("w2", "w-2", "bench", "sales", "full-time", "full time"), new UsLocationMatcher());
    }

    private Optional<RejectionReason> reasonFor(JobPostResponse post) {
        return jobFilter.rejectionReason(post, DEFAULT_CRITERIA);
    }

    @Test
    @DisplayName("A recent US C2C Java post is relevant")
    void relevantPostIsAccepted() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "Open for C2C candidates.", 3);

        assertEquals(Optional.empty(), reasonFor(post));
        assertEquals(1, jobFilter.filter(List.of(post), DEFAULT_CRITERIA).size());
    }

    @Test
    @DisplayName("Corp-to-Corp wording counts as C2C")
    void corpToCorpWordingIsAccepted() {
        JobPostResponse post = TestData.job("Java Developer", "Austin, TX", "Corp to Corp only.", 1);

        assertEquals(Optional.empty(), reasonFor(post));
    }

    @Test
    @DisplayName("A post older than 24 hours is rejected")
    void oldPostIsRejected() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "C2C role.", 30);

        assertEquals(Optional.of(RejectionReason.OUTSIDE_TIME_WINDOW), reasonFor(post));
    }

    @Test
    @DisplayName("A longer window includes older posts")
    void longerWindowIncludesOlderPost() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "C2C role.", 30);

        List<JobPostResponse> result = jobFilter.filter(List.of(post), new JobFilterCriteria(null, null, 72));

        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("A post without C2C wording is rejected")
    void postWithoutC2cIsRejected() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "Great Java role.", 2);

        assertEquals(Optional.of(RejectionReason.NOT_C2C), reasonFor(post));
    }

    @Test
    @DisplayName("W2 posts are excluded")
    void w2PostIsExcluded() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "C2C or W2 both fine. W2 preferred.", 2);

        assertEquals(Optional.of(RejectionReason.EXCLUDED_KEYWORD), reasonFor(post));
    }

    @Test
    @DisplayName("Bench, sales and full-time posts are excluded")
    void otherExcludedKeywordsAreRejected() {
        assertEquals(Optional.of(RejectionReason.EXCLUDED_KEYWORD),
                reasonFor(TestData.job("Bench Java Developer", "Dallas, TX", "C2C", 2)));
        assertEquals(Optional.of(RejectionReason.EXCLUDED_KEYWORD),
                reasonFor(TestData.job("Java Developer", "Dallas, TX", "C2C. Inside sales experience.", 2)));
        assertEquals(Optional.of(RejectionReason.EXCLUDED_KEYWORD),
                reasonFor(TestData.job("Java Developer", "Dallas, TX", "C2C. This is a Full-Time role.", 2)));
        assertEquals(Optional.of(RejectionReason.EXCLUDED_KEYWORD),
                reasonFor(TestData.job("Java Developer", "Dallas, TX", "C2C. Full time position.", 2)));
    }

    @Test
    @DisplayName("A negated keyword such as 'no W2' does not exclude the post")
    void negatedKeywordIsNotExcluded() {
        JobPostResponse post = TestData.job("Java Developer", "Dallas, TX", "C2C only, no W2 and not full-time.", 2);

        assertEquals(Optional.empty(), reasonFor(post));
    }

    @Test
    @DisplayName("Words that merely contain a keyword are not excluded (Salesforce is not sales)")
    void keywordInsideAnotherWordIsNotExcluded() {
        JobPostResponse post = TestData.job("Salesforce Java Developer", "Dallas, TX", "C2C role.", 2);

        assertEquals(Optional.empty(), reasonFor(post));
    }

    @Test
    @DisplayName("Non-US locations are rejected")
    void nonUsLocationIsRejected() {
        assertEquals(Optional.of(RejectionReason.NOT_US_LOCATION),
                reasonFor(TestData.job("Java Developer", "London, United Kingdom", "C2C role.", 2)));
        assertEquals(Optional.of(RejectionReason.NOT_US_LOCATION),
                reasonFor(TestData.job("Java Developer", "Hyderabad, India", "C2C role.", 2)));
    }

    @Test
    @DisplayName("Role words must all appear in the title")
    void roleMustMatchTitle() {
        JobPostResponse java = TestData.job("Sr. Java Full Stack Developer", "Dallas, TX", "C2C role.", 2);
        JobPostResponse python = TestData.job("Python Developer", "Dallas, TX", "C2C role.", 2);
        JobFilterCriteria criteria = new JobFilterCriteria("java developer", null, null);

        List<JobPostResponse> result = jobFilter.filter(List.of(java, python), criteria);

        assertEquals(List.of(java), result);
        assertEquals(Optional.of(RejectionReason.ROLE_MISMATCH), jobFilter.rejectionReason(python, criteria));
    }

    @Test
    @DisplayName("Role 'java' does not match JavaScript")
    void roleMatchesWholeWordsOnly() {
        JobPostResponse javascript = TestData.job("JavaScript Developer", "Dallas, TX", "C2C role.", 2);

        assertEquals(Optional.of(RejectionReason.ROLE_MISMATCH),
                jobFilter.rejectionReason(javascript, new JobFilterCriteria("java", null, null)));
    }

    @Test
    @DisplayName("Extra location text accepts a state name or its code")
    void locationFilterUnderstandsStateNameAndCode() {
        JobPostResponse dallas = TestData.job("Java Developer", "Dallas, TX", "C2C role.", 2);
        JobPostResponse chicago = TestData.job("Java Developer Two", "Chicago, IL", "C2C role.", 2);

        assertEquals(List.of(dallas),
                jobFilter.filter(List.of(dallas, chicago), new JobFilterCriteria(null, "Texas", null)));
        assertEquals(List.of(dallas),
                jobFilter.filter(List.of(dallas, chicago), new JobFilterCriteria(null, "tx", null)));
        assertEquals(Optional.of(RejectionReason.LOCATION_MISMATCH),
                jobFilter.rejectionReason(chicago, new JobFilterCriteria(null, "Texas", null)));
    }

    @Test
    @DisplayName("Results are sorted newest first")
    void resultsAreSortedNewestFirst() {
        JobPostResponse older = TestData.job("Java Developer Old", "Dallas, TX", "C2C role.", 10);
        JobPostResponse newer = TestData.job("Java Developer New", "Dallas, TX", "C2C role.", 1);

        List<JobPostResponse> result = jobFilter.filter(List.of(older, newer), DEFAULT_CRITERIA);

        assertEquals(List.of(newer, older), result);
    }

    @Test
    @DisplayName("Rejections are counted per reason")
    void rejectionsAreGroupedByReason() {
        List<JobPostResponse> posts = List.of(
                TestData.job("Java Developer A", "Dallas, TX", "C2C role.", 2),
                TestData.job("Java Developer B", "Dallas, TX", "C2C role. W2 only.", 2),
                TestData.job("Java Developer C", "Dallas, TX", "C2C role. W2 only.", 3),
                TestData.job("Java Developer D", "Dallas, TX", "C2C role.", 90));

        assertEquals(java.util.Map.of("EXCLUDED_KEYWORD", 2L, "OUTSIDE_TIME_WINDOW", 1L),
                jobFilter.countRejections(posts, DEFAULT_CRITERIA));
    }

    @Test
    @DisplayName("An invalid look-back window is rejected")
    void invalidHoursAreRejected() {
        InvalidRequestException zero = assertThrows(InvalidRequestException.class,
                () -> jobFilter.resolveHours(0));
        assertTrue(zero.getMessage().contains("between 1 and"));
        assertThrows(InvalidRequestException.class, () -> jobFilter.resolveHours(100000));
        assertEquals(24, jobFilter.resolveHours(null));
    }
}
