package com.akili.api.services.dto;

import java.util.UUID;

/** Quiz créé. Volontairement minimal : ni signature ni indication d'adaptation. */
public record GeneratedQuizDTO(UUID quizId, int questionCount) {
}
