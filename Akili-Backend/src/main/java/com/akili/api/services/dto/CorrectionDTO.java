package com.akili.api.services.dto;

import com.akili.api.data.jpa.QuestionType;

import java.util.List;
import java.util.UUID;

public record CorrectionDTO(
        UUID questionId,
        int position,
        QuestionType type,
        String prompt,
        List<OptionDTO> options,
        String yourAnswer,
        boolean correct,
        boolean revealed,
        boolean hintUsed,
        String correctAnswer,
        String explanation
) {
}
