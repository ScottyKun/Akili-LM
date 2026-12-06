package com.akili.api.services.dto;

/** État d'une question dans une tentative. {@code correctAnswer} et {@code explanation} ne sont remplis qu'une fois la question verrouillée. */
public record AnswerStateDTO(
        String answer,
        Boolean correct,
        int tries,
        boolean hintUsed,
        boolean revealed,
        boolean locked,
        String correctAnswer,
        String explanation
) {
}
