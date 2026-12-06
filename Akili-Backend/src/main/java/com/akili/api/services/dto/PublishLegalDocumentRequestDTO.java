package com.akili.api.services.dto;

import com.akili.api.data.jpa.LegalDocumentType;
import jakarta.validation.constraints.*;

public record PublishLegalDocumentRequestDTO(
        @NotNull LegalDocumentType type,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9._-]{1,30}$") String version,
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 100_000) String content
) {
}
