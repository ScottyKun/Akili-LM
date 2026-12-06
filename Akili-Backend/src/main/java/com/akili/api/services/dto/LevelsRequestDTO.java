package com.akili.api.services.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record LevelsRequestDTO(@NotEmpty List<@Valid LevelDTO> levels) {
}
