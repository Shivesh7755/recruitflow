package com.jpitstaffing.recruitflow.dto;

import java.time.Instant;

/**
 * An outreach e-mail. {@code status} is DRAFT for a preview, or SIMULATED_SENT once it was "sent".
 * No real e-mail is ever delivered by RecruitFlow.
 */
public record EmailDraftResponse(
        Long logId,
        Long candidateId,
        Long jobId,
        String templateType,
        String to,
        String subject,
        String body,
        String status,
        Instant createdAt,
        String note) {
}
