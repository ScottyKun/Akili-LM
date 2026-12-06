package com.akili.api.services.dto;

import jakarta.validation.constraints.*;

public record CurriculumItemDTO(@NotBlank String subjectCode, boolean defaultSelected) {
}
