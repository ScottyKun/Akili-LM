package com.akili.api.services.dto;

import java.util.UUID;

/**
 * Résultat d'une réponse à une question de séance.
 */
public record AnswerResultDTO(
        UUID questionId,
        Boolean correct,
        int tries,
        int remainingTries,
        boolean locked,
        boolean revealed,
        String correctAnswer,
        String explanation
) {
}
