package com.akili.api.services.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Liste complète des élèves suivis par un enseignant spécialisé (remplace la précédente). */
public record FollowedStudentsRequestDTO(@NotNull(message = "La liste est obligatoire") List<UUID> userIds) {
}
