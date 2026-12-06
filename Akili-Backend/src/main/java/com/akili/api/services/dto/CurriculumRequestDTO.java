package com.akili.api.services.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Programme complet d'une classe ; l'ordre de la liste devient l'ordre d'affichage. */
public record CurriculumRequestDTO(@NotNull List<@Valid CurriculumItemDTO> subjects) {
}
