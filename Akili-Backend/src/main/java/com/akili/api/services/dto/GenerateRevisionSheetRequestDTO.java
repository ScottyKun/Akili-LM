package com.akili.api.services.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Demande de fiche de révision pour un cours de l'élève. */
public record GenerateRevisionSheetRequestDTO(@NotNull(message = "Le cours est obligatoire") UUID notebookId) {
}
