package com.akili.api.services.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessionExportDTO(UUID id, UUID notebookId, String subjectCode, String title, Instant createdAt,
                               List<CorrectionDTO> questions) {
}
