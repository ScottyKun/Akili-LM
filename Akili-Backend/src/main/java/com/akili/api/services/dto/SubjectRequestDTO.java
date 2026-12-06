package com.akili.api.services.dto;

import jakarta.validation.constraints.*;

/** Création ou modification d'une matière. Le code est généré par le backend à partir du libellé, à la création. */
public record SubjectRequestDTO(
        @NotBlank @Size(max = 80) String label,
        @NotBlank @Pattern(regexp = "^[a-z0-9-]{1,40}$", message = "nom d'icône Lucide en kebab-case (ex. book-open)") String icon,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "couleur au format #RRGGBB") String color,
        /** Facultatif : à la création, la fin de liste ; en modification, l'ordre actuel est conservé. */
        Integer sortOrder,
        Boolean active
) {
}
