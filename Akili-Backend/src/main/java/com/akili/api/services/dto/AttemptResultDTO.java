package com.akili.api.services.dto;

import java.util.List;
import java.util.UUID;

/** Bilan d'une séance de révision terminée. */
public record AttemptResultDTO(
        UUID attemptId,
        UUID sessionId,
        String sessionTitle,
        int correctCount,
        int questionCount,
        int scorePercent,
        long durationSeconds,
        XpGainDTO xp,
        LevelUpDTO levelUp,
        ProgressSummaryDTO progress,
        List<CorrectionDTO> corrections
) {
}
