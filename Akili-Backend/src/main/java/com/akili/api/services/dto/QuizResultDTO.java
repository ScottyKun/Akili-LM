package com.akili.api.services.dto;

import java.util.List;
import java.util.UUID;

/** Bilan d'un quiz du Studio, recorrigé par le backend. */
public record QuizResultDTO(
        UUID quizId,
        String quizTitle,
        int correctCount,
        int questionCount,
        int scorePercent,
        long durationSeconds,
        XpGainDTO xp,
        LevelUpDTO levelUp,
        ProgressSummaryDTO progress,
        List<QuizCorrectionDTO> corrections
) {
}
