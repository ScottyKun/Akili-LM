package com.akili.api.services.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Demande de quiz pour un cours. {@code questionCount} est ignoré quand le profil de l'élève fixe un nombre de
 * questions (réglage de l'enseignant spécialisé).
 */
public record GenerateStudioQuizRequestDTO(
        @NotNull(message = "Le cours est obligatoire") UUID notebookId,
        @Min(value = 3, message = "3 questions minimum") @Max(value = 20, message = "20 questions maximum") Integer questionCount
) {
}
