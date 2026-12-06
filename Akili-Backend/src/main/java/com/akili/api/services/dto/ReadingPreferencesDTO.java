package com.akili.api.services.dto;

import java.util.List;
import java.util.Map;

/**
 * Réglages de lecture de l'élève (proposés à tous les élèves, adaptés ou non).
 * Ne contient ni trouble, ni signature, ni mention d'adaptation.
 *
 * @param values   valeurs à appliquer à l'affichage (paramètres FRONT et BOTH), typées : booléen, nombre ou texte
 * @param editable réglages que l'élève peut changer lui-même, avec leur valeur actuelle
 */
public record ReadingPreferencesDTO(Map<String, Object> values, List<EditableSettingDTO> editable) {

    /** @param custom l'élève a lui-même changé ce réglage */
    public record EditableSettingDTO(String key, String label, String description, String valueType,
                                     List<String> allowedValues, Integer min, Integer max, Object value, boolean custom) {
    }
}
