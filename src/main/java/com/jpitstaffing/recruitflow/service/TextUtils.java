package com.jpitstaffing.recruitflow.service;

import java.util.Locale;

/** Small reusable string helpers used across the service layer. */
public final class TextUtils {

    private TextUtils() {
    }

    /** Trims the value; returns null when it is null or blank. */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Returns the first value that is not null/blank (trimmed), or null when all are blank. */
    public static String firstNonBlank(String... values) {
        for (String value : values) {
            String trimmed = trimToNull(value);
            if (trimmed != null) {
                return trimmed;
            }
        }
        return null;
    }

    /** Trims and lower-cases an e-mail address; returns null for blank input. */
    public static String normalizeEmail(String email) {
        String trimmed = trimToNull(email);
        return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
    }

    /** Returns an empty string instead of null. */
    public static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
