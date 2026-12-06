package com.akili.api.services.dto;

import java.util.List;

/** Catalogue pédagogique : classes (avec leur programme) et matières. */
public record CatalogDTO(List<GradeDTO> grades, List<SubjectDTO> subjects) {
}
