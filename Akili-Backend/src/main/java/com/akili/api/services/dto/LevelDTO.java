package com.akili.api.services.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LevelDTO(@NotNull @Min(1) Integer level, @NotBlank @Size(max = 60) String title, @NotNull @Min(0) Integer xpThreshold) {
}
