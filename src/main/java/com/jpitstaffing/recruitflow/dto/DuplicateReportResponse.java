package com.jpitstaffing.recruitflow.dto;

import java.util.List;

/** Result of a duplicate check. */
public record DuplicateReportResponse(int totalChecked, int uniqueCount, List<DuplicateEntry> duplicates) {
}
