package com.jpitstaffing.recruitflow.dto;

/**
 * Search criteria for relevant C2C jobs.
 *
 * @param role     optional role words that must all appear in the job title, e.g. "java developer"
 * @param location optional extra location text (city, state name or state code), e.g. "TX" or "Texas"
 * @param hours    optional look-back window in hours; the configured default (24) is used when null
 */
public record JobFilterCriteria(String role, String location, Integer hours) {
}
