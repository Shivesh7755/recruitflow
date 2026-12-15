package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.DuplicateEntry;
import com.jpitstaffing.recruitflow.dto.DuplicateReportResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DuplicateDetectorTest {

    private final DuplicateDetector detector = new DuplicateDetector();

    @Test
    @DisplayName("Posts with different IDs and URLs are all unique")
    void uniquePostsAreNotFlagged() {
        List<JobPostRequest> posts = List.of(
                TestData.request("1001", "https://www.linkedin.com/feed/update/1001"),
                TestData.request("1002", "https://www.linkedin.com/feed/update/1002"));

        DuplicateReportResponse report = detector.check(posts, Set.of(), Set.of());

        assertEquals(2, report.totalChecked());
        assertEquals(2, report.uniqueCount());
        assertEquals(0, report.duplicates().size());
    }

    @Test
    @DisplayName("The same activity ID inside one batch is a duplicate; the first post is kept")
    void repeatedActivityIdInBatchIsDuplicate() {
        List<JobPostRequest> posts = List.of(
                TestData.request("1001", "https://www.linkedin.com/feed/update/a"),
                TestData.request("1001", "https://www.linkedin.com/feed/update/b"));

        DuplicateReportResponse report = detector.check(posts, Set.of(), Set.of());

        assertEquals(1, report.duplicates().size());
        DuplicateEntry duplicate = report.duplicates().get(0);
        assertEquals(1, duplicate.index());
        assertEquals(DuplicateDetector.ACTIVITY_ID_IN_BATCH, duplicate.reason());
        assertEquals(List.of(posts.get(0)), detector.uniquePosts(posts, report));
    }

    @Test
    @DisplayName("The same post URL written differently (www, http, query string, slash) is a duplicate")
    void sameUrlWithDifferentSpellingIsDuplicate() {
        List<JobPostRequest> posts = List.of(
                TestData.request("2001", "https://www.linkedin.com/feed/update/xyz"),
                TestData.request("2002", "http://LinkedIn.com/feed/update/xyz/?utm_source=share#top"));

        DuplicateReportResponse report = detector.check(posts, Set.of(), Set.of());

        assertEquals(1, report.duplicates().size());
        assertEquals(DuplicateDetector.POST_URL_IN_BATCH, report.duplicates().get(0).reason());
        assertEquals("https://linkedin.com/feed/update/xyz", report.duplicates().get(0).postUrl());
    }

    @Test
    @DisplayName("Posts already stored in the database are duplicates")
    void postsAlreadyInDatabaseAreDuplicates() {
        List<JobPostRequest> posts = List.of(
                TestData.request("3001", "https://linkedin.com/feed/update/new"),
                TestData.request("9999", "https://linkedin.com/feed/update/other"),
                TestData.request("3003", "https://linkedin.com/feed/update/stored"));

        DuplicateReportResponse report = detector.check(posts,
                Set.of("9999"), Set.of("https://linkedin.com/feed/update/stored"));

        assertEquals(2, report.duplicates().size());
        assertEquals(DuplicateDetector.ACTIVITY_ID_IN_DATABASE, report.duplicates().get(0).reason());
        assertEquals(DuplicateDetector.POST_URL_IN_DATABASE, report.duplicates().get(1).reason());
        assertEquals(1, report.uniqueCount());
        assertEquals(List.of(posts.get(0)), detector.uniquePosts(posts, report));
    }

    @Test
    @DisplayName("A skipped duplicate does not block a later, different post")
    void skippedDuplicateDoesNotReserveItsOtherKey() {
        List<JobPostRequest> posts = List.of(
                TestData.request("4001", "https://linkedin.com/feed/update/one"),
                TestData.request("4002", "https://linkedin.com/feed/update/one"),
                TestData.request("4002", "https://linkedin.com/feed/update/two"));

        DuplicateReportResponse report = detector.check(posts, Set.of(), Set.of());

        assertEquals(1, report.duplicates().size());
        assertEquals(1, report.duplicates().get(0).index());
        assertEquals(2, report.uniqueCount());
    }

    @Test
    @DisplayName("URL normaliser produces one canonical form")
    void urlNormaliserCleansUrls() {
        assertEquals("https://linkedin.com/posts/abc", UrlNormalizer.normalize(" HTTP://www.LinkedIn.com/posts/abc/?x=1 "));
        assertEquals("https://linkedin.com/posts/abc", UrlNormalizer.normalize("https://linkedin.com/posts/abc#section"));
        assertNull(UrlNormalizer.normalize("   "));
        assertNull(UrlNormalizer.normalize(null));
    }
}
