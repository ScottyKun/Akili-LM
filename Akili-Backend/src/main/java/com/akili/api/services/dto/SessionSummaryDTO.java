package com.akili.api.services.dto;

import java.time.Instant;
import java.util.UUID;

public record SessionSummaryDTO(
        UUID id,
        UUID notebookId,
        SubjectDTO subject,
        String title,
        int questionCount,
        Instant createdAt,
        long attemptsCompleted,
        Integer bestScorePercent,
        UUID inProgressAttemptId
) {
}
