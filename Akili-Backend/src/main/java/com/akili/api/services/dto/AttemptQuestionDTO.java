package com.akili.api.services.dto;

import com.akili.api.data.jpa.QuestionType;

import java.util.List;
import java.util.UUID;

/** Question telle que l'élève la voit : jamais la bonne réponse tant qu'il n'a pas répondu. */
public record AttemptQuestionDTO(
        UUID id,
        int position,
        QuestionType type,
        String prompt,
        List<OptionDTO> options,
        boolean hasHint,
        AnswerStateDTO state
) {
}
