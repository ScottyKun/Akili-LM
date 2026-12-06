package com.akili.api.services.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Nouvel ordre d'affichage : tous les codes (classes ou matières), du premier au dernier. */
public record OrderRequestDTO(@NotEmpty List<@NotBlank String> codes) {
}
