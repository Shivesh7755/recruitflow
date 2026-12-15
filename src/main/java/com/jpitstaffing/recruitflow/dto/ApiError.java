package com.jpitstaffing.recruitflow.dto;

import java.time.Instant;
import java.util.List;

/** The single error format returned for every failed request. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details) {
}
