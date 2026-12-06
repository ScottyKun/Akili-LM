package com.akili.api.services.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Paramétrage d'adaptation d'un élève (espace enseignant).
 *
 * @param profiles  codes des troubles cochés
 * @param overrides pré-réglages de l'enseignant (clé → valeur)
 * @param effective valeur finale de chaque paramètre et sa provenance
 * @param signature skills appliqués et leur version (« dys-famille@1+dys-dyslexie@1 »)
 */
public record StudentAdaptationDTO(UUID userId, String firstName, String gradeCode, boolean enabled, List<String> profiles,
                                   Map<String, String> overrides, List<EffectiveParameterDTO> effective, String signature,
                                   Instant updatedAt) {

    /** @param source DEFAULT, FAMILY:&lt;code&gt;, PROFILE:&lt;code&gt;, TEACHER ou STUDENT */
    public record EffectiveParameterDTO(String key, String value, String source) {
    }
}
