package com.jpitstaffing.recruitflow.dto;

/**
 * One duplicate found in a list of posts.
 *
 * @param index      position of the duplicate in the submitted list (starting at 0)
 * @param activityId activity ID of the duplicate post
 * @param postUrl    post URL of the duplicate post
 * @param reason     why it is a duplicate, e.g. ACTIVITY_ID_ALREADY_IN_DATABASE or POST_URL_REPEATED_IN_BATCH
 */
public record DuplicateEntry(int index, String activityId, String postUrl, String reason) {
}
