package com.akili.api.services.dto;

import java.util.List;
import java.util.UUID;

/** Élève suivi, vu par l'enseignant spécialisé. */
public record TeacherStudentDTO(UUID userId, String firstName, String gradeCode, String establishmentName,
                                boolean adaptationEnabled, List<String> profileLabels) {
}
