package com.akili.api.services.dto;

import java.util.List;
import java.util.UUID;

public record QuizCorrectionDTO(
        UUID questionId,
        int number,
        String prompt,
        List<OptionDTO> options,
        String yourOptionId,
        boolean correct,
        String correctOptionId,
        String correctAnswer,
        String explanation,
        boolean hintUsed
) {
}
