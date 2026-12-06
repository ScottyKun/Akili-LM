package com.akili.api.services.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Réponses d'un quiz du Studio (public.quizzes), envoyées en une fois à la validation.
 *
 * @param hintsUsed       questions pour lesquelles l'indice a été affiché
 * @param durationSeconds temps passé, tel que mesuré par le navigateur (indicatif)
 */
public record QuizResultRequestDTO(
        @NotNull UUID quizId,
        @NotNull List<@Valid QuizAnswerDTO> answers,
        List<UUID> hintsUsed,
        @Min(0) @Max(86_400) Integer durationSeconds
) {
}
