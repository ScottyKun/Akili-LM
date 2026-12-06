package com.akili.api.services.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Rattache un élève existant (déjà inscrit sur Akili) à un établissement, par l'email de son compte. */
public record AttachStudentRequestDTO(@NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") String email) {
}
