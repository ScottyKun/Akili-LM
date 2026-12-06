package com.akili.api.services.dto;

import jakarta.validation.constraints.*;

/**
 * Création ou modification d'une classe. Le code est aussi le nom affiché (« 6e », « Terminale ») ;
 * en modification, un code différent de celui de l'URL renomme la classe.
 */
public record GradeRequestDTO(
        @NotBlank
        @Pattern(regexp = "^[\\p{L}\\p{N}]([\\p{L}\\p{N} -]{0,18}[\\p{L}\\p{N}])?$",
                message = "lettres, chiffres, espaces et tirets, 20 caractères max")
        String code,
        /** Facultatif : à la création, la fin de liste ; en modification, l'ordre actuel est conservé. */
        Integer sortOrder,
        Boolean active
) {
}
