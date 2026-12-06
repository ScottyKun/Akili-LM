package com.akili.api.services.dto;

import java.util.UUID;

public record MeDTO(UUID id, String email, String role, boolean anonymous) {
}
