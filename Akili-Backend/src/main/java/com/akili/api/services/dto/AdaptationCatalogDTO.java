package com.akili.api.services.dto;

import java.util.List;

/** Ce qu'un enseignant spécialisé peut régler : familles et troubles, paramètres. */
public record AdaptationCatalogDTO(List<FamilyDTO> families, List<AdaptationParameterDTO> parameters) {

    public record FamilyDTO(String code, String label, List<ProfileOptionDTO> profiles) {
    }

    public record ProfileOptionDTO(String code, String label, String description) {
    }
}
