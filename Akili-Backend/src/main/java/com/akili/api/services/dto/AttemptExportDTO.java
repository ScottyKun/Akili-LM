package com.akili.api.services.dto;

import com.akili.api.data.jpa.AttemptStatus;

import java.time.Instant;
import java.util.UUID;

public record AttemptExportDTO(UUID id, UUID sessionId, AttemptStatus status, Instant startedAt, Instant completedAt,
                               Integer correctCount, int questionCount, Integer scorePercent, Integer xpAwarded) {
}
