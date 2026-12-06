package com.akili.api.services.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Correction manuelle d'XP par un admin (bug, triche constatée…). Toujours tracée avec une note. */
public record XpAdjustmentRequestDTO(
        @NotNull UUID userId,
        @NotNull @Min(-10_000) @Max(10_000) Integer amount,
        @NotBlank @Size(max = 255) String note
) {
}
