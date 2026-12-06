package com.akili.api.services.dto;

import java.util.List;

/** @param message explication quand aucun XP n'est accordé (limite quotidienne atteinte pour cette séance ou ce quiz) */
public record XpGainDTO(int total, List<XpLineDTO> breakdown, String message) {
}
