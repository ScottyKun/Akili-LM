package com.akili.api.services.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

/**
 * Paramétrage saisi par l'enseignant spécialisé. Remplace entièrement le précédent.
 *
 * @param overrides pré-réglages (clé → valeur) ; une valeur vide ou absente revient à la valeur calculée
 */
public record UpdateStudentAdaptationRequestDTO(
        @NotNull(message = "Indique si l'adaptation est active") Boolean enabled,
        List<String> profiles,
        Map<String, String> overrides
) {
}
