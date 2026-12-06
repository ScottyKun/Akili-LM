package com.akili.api.config.properties;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties(prefix = "akili.cors")
public record CorsProperties(@NotEmpty List<String> allowedOrigins) {
}
