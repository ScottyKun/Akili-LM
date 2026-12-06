package com.akili.api.services.dto;

import com.akili.api.data.jpa.StaffRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InviteStaffRequestDTO(
        @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide") @Size(max = 320) String email,
        @NotNull(message = "Le rôle est obligatoire") StaffRole role,
        @Size(max = 80, message = "80 caractères maximum") String displayName
) {
}
