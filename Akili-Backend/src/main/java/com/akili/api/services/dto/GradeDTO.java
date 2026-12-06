package com.akili.api.services.dto;

import java.util.List;

public record GradeDTO(String code, Integer sortOrder, boolean active, List<GradeSubjectDTO> subjects) {
}
