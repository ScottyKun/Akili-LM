package com.akili.api.services.dto;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/**
 * Fiche de révision telle que l'élève la voit : carte mentale (branches, exemple résolu, alertes…).
 * Sans signature des skills ni liste des ajouts : rien n'indique une adaptation.
 */
public record RevisionSheetDTO(UUID id, UUID notebookId, String title, JsonNode sheet, Instant createdAt) {
}
