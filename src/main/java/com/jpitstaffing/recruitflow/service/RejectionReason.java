package com.jpitstaffing.recruitflow.service;

/** The first rule a job post failed when it was filtered. */
public enum RejectionReason {
    OUTSIDE_TIME_WINDOW,
    NOT_C2C,
    EXCLUDED_KEYWORD,
    NOT_US_LOCATION,
    ROLE_MISMATCH,
    LOCATION_MISMATCH
}
