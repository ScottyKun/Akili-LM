package com.akili.api.services.dto;

import java.util.UUID;

/** Élève rattaché à un établissement. L'administration ne voit que « adaptation active : oui / non ». */
public record EstablishmentStudentDTO(UUID userId, String firstName, String email, String gradeCode, boolean adaptationActive) {
}
