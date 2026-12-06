package com.akili.api.services.dto;

import com.akili.api.data.jpa.XpReason;

public record XpLineDTO(XpReason reason, String label, int amount) {
}
