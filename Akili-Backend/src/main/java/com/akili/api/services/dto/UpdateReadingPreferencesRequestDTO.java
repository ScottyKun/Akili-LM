package com.akili.api.services.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

/** Réglages modifiés (clé → valeur en texte : « true », « 130 », « andika ») ; null = revenir au réglage par défaut. */
public record UpdateReadingPreferencesRequestDTO(@NotNull(message = "Aucun réglage reçu") Map<String, String> values) {
}
