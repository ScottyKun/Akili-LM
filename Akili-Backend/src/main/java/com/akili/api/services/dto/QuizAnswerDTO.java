package com.akili.api.services.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** @param optionId identifiant de l'option choisie (champ {@code id} des options de public.quiz_questions) */
public record QuizAnswerDTO(@NotNull UUID questionId, @NotBlank @Size(max = 100) String optionId) {
}
