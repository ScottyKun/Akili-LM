package com.akili.api.services.dto;

public record GameRuleDTO(String key, int value, String description, int defaultValue, int min, int max) {
}
