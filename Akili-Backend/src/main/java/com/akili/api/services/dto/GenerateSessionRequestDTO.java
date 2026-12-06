package com.akili.api.services.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * @param notebookId    cours (public.notebooks.id) dont on tire les questions
 * @param questionCount optionnel, 5 par défaut
 */
public record GenerateSessionRequestDTO(@NotNull UUID notebookId, @Min(3) @Max(20) Integer questionCount) {
}
