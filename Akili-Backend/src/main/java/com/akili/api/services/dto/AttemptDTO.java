package com.akili.api.services.dto;

import com.akili.api.data.jpa.AttemptStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AttemptDTO(
        UUID id,
        SessionSummaryDTO session,
        AttemptStatus status,
        Instant startedAt,
        Instant completedAt,
        int maxTries,
        List<AttemptQuestionDTO> questions
) {
}
