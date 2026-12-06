package com.akili.api.services.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EstablishmentRequestDTO(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 120, message = "120 caractères maximum") String name,
        @Size(max = 80, message = "80 caractères maximum") String city,
        Boolean active
) {
}
