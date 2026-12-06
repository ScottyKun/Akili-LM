package com.akili.api.services.dto;

import java.util.List;
import java.util.UUID;

/**
 * Profil élève.
 *
 * @param subjects           matières suivies, dans l'ordre du programme de la classe
 * @param admin              l'utilisateur a le rôle {@code admin} (gestion du catalogue, du barème, des documents)
 * @param onboardingRequired prénom ou classe manquants : le frontend doit les demander
 * @param pendingConsents    documents en vigueur pas encore acceptés : le frontend doit demander l'accord
 * @param roles              espaces auxquels le compte a accès : {@code student}, {@code admin},
 *                           {@code specialist_teacher}, {@code establishment_manager}
 */
public record ProfileDTO(
        UUID id,
        String email,
        String firstName,
        GradeRefDTO grade,
        List<SubjectDTO> subjects,
        boolean admin,
        boolean onboardingRequired,
        List<LegalDocumentSummaryDTO> pendingConsents,
        List<String> roles
) {
}
