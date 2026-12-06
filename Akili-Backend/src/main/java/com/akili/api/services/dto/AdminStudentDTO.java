package com.akili.api.services.dto;

import java.time.Instant;
import java.util.UUID;

/** Ligne de la liste des élèves (écran d'administration). */
public record AdminStudentDTO(
        UUID userId,
        String firstName,
        String email,
        GradeRefDTO grade,
        int subjectCount,
        long totalXp,
        int level,
        long sessionsCompleted,
        Instant lastActivityAt,
        Instant registeredAt,
        /** Adaptation pédagogique appliquée (oui / non) : l'administration ne voit jamais les troubles. */
        boolean adaptationActive
) {
}
