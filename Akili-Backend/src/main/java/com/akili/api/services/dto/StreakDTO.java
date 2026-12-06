package com.akili.api.services.dto;

import java.time.LocalDate;

/**
 * @param current     jours consécutifs avec au moins une séance terminée (aujourd'hui compris, ou jusqu'à hier si rien aujourd'hui)
 * @param activeToday une séance a déjà été terminée aujourd'hui
 */
public record StreakDTO(int current, int best, boolean activeToday, LocalDate lastActivityDate) {
}
