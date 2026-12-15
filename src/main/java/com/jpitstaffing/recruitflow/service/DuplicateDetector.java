package com.jpitstaffing.recruitflow.service;

import com.jpitstaffing.recruitflow.dto.DuplicateEntry;
import com.jpitstaffing.recruitflow.dto.DuplicateReportResponse;
import com.jpitstaffing.recruitflow.dto.JobPostRequest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Finds duplicate job posts. Two posts are duplicates when they share an activity ID or a post URL
 * (URLs are compared after {@link UrlNormalizer} cleans them up). The first post wins; later ones are duplicates.
 * Posts are compared against the database (the sets passed in) and against each other inside the same batch.
 */
public class DuplicateDetector {

    public static final String ACTIVITY_ID_IN_DATABASE = "ACTIVITY_ID_ALREADY_IN_DATABASE";
    public static final String ACTIVITY_ID_IN_BATCH = "ACTIVITY_ID_REPEATED_IN_BATCH";
    public static final String POST_URL_IN_DATABASE = "POST_URL_ALREADY_IN_DATABASE";
    public static final String POST_URL_IN_BATCH = "POST_URL_REPEATED_IN_BATCH";

    public DuplicateReportResponse check(List<JobPostRequest> posts,
                                         Set<String> existingActivityIds,
                                         Set<String> existingPostUrls) {
        Set<String> knownIds = new HashSet<>(existingActivityIds);
        Set<String> knownUrls = new HashSet<>(existingPostUrls);
        Set<String> batchIds = new HashSet<>();
        Set<String> batchUrls = new HashSet<>();
        List<DuplicateEntry> duplicates = new ArrayList<>();

        for (int index = 0; index < posts.size(); index++) {
            JobPostRequest post = posts.get(index);
            String activityId = TextUtils.trimToNull(post.activityId());
            String url = UrlNormalizer.normalize(post.postUrl());

            String reason = findReason(activityId, url, knownIds, knownUrls, batchIds, batchUrls);
            if (reason != null) {
                duplicates.add(new DuplicateEntry(index, activityId, url, reason));
            } else {
                if (activityId != null) {
                    batchIds.add(activityId);
                }
                if (url != null) {
                    batchUrls.add(url);
                }
            }
        }
        return new DuplicateReportResponse(posts.size(), posts.size() - duplicates.size(), duplicates);
    }

    /** Returns the posts that are NOT listed as duplicates in the report, keeping their order. */
    public List<JobPostRequest> uniquePosts(List<JobPostRequest> posts, DuplicateReportResponse report) {
        Set<Integer> duplicateIndexes = report.duplicates().stream()
                .map(DuplicateEntry::index)
                .collect(Collectors.toSet());
        return IntStream.range(0, posts.size())
                .filter(index -> !duplicateIndexes.contains(index))
                .mapToObj(posts::get)
                .toList();
    }

    private String findReason(String activityId, String url, Set<String> knownIds, Set<String> knownUrls,
                              Set<String> batchIds, Set<String> batchUrls) {
        if (activityId != null && knownIds.contains(activityId)) {
            return ACTIVITY_ID_IN_DATABASE;
        }
        if (activityId != null && batchIds.contains(activityId)) {
            return ACTIVITY_ID_IN_BATCH;
        }
        if (url != null && knownUrls.contains(url)) {
            return POST_URL_IN_DATABASE;
        }
        if (url != null && batchUrls.contains(url)) {
            return POST_URL_IN_BATCH;
        }
        return null;
    }
}
