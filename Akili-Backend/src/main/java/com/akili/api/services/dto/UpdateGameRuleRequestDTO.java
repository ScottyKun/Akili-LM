package com.akili.api.services.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateGameRuleRequestDTO(@NotNull Integer value) {
}
