package com.akili.api.services.dto;

import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Mise à jour partielle : seuls les champs non nuls sont appliqués.
 * Changer de classe sans préciser {@code subjectCodes} réinitialise les matières au programme par défaut de la nouvelle classe.
 */
public record UpdateProfileRequestDTO(
        @Size(min = 1, max = 60) String firstName,
        String gradeCode,
        @Size(min = 1, max = 40) List<String> subjectCodes
) {
}
