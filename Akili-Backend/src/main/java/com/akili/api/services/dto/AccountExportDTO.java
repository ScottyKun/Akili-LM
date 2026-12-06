package com.akili.api.services.dto;

import java.time.Instant;
import java.util.List;

/** Export RGPD (droit d'accès et à la portabilité) : toutes les données détenues par le backend sur l'élève. */
public record AccountExportDTO(
        Instant exportedAt,
        ProfileDTO profile,
        List<ConsentDTO> consents,
        List<SessionExportDTO> sessions,
        List<AttemptExportDTO> attempts,
        List<XpActivityDTO> xpEvents,
        AdaptationExportDTO adaptation
) {

    /**
     * Données d'adaptation détenues sur l'élève (droit d'accès RGPD) : paramétrage saisi par l'enseignant spécialisé
     * et réglages de lecture choisis par l'élève.
     */
    public record AdaptationExportDTO(boolean enabled, java.util.List<String> profiles, java.util.Map<String, String> teacherSettings,
                                      java.util.Map<String, String> readingPreferences) {
    }
}
