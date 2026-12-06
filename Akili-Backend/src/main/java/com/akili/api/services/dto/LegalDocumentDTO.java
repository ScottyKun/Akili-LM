package com.akili.api.services.dto;

import com.akili.api.data.jpa.LegalDocumentType;

import java.time.Instant;
import java.util.UUID;

public record LegalDocumentDTO(UUID id, LegalDocumentType type, String version, String title, String content,
                               Instant publishedAt) {
}
