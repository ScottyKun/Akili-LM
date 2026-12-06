package com.akili.api.services.dto;

import java.util.UUID;

/** Établissement (liste de l'administration). */
public record EstablishmentDTO(UUID id, String name, String city, boolean active, long staffCount, long studentCount) {
}
