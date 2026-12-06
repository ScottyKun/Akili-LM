package com.akili.api.services.dto;

import java.util.List;

/**
 * Paramètre réglable.
 *
 * @param scope     FRONT (affichage), AI (règles du modèle) ou BOTH
 * @param valueType BOOL, INT ou ENUM
 */
public record AdaptationParameterDTO(String key, String label, String description, String scope, String valueType,
                                     List<String> allowedValues, Integer min, Integer max, String defaultValue,
                                     boolean studentEditable) {
}
