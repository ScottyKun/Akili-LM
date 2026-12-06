package com.akili.api.services.dto;

/** Matière au programme d'une classe. */
public record GradeSubjectDTO(String subjectCode, Integer sortOrder, boolean defaultSelected) {
}
