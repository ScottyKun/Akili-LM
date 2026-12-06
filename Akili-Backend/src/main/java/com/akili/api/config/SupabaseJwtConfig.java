package com.akili.api.config;

import com.akili.api.config.properties.SupabaseProperties;
import com.akili.api.security.SupabaseJwtDecoder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Configuration
@EnableConfigurationProperties(SupabaseProperties.class)
public class SupabaseJwtConfig {

    @Bean
    JwtDecoder jwtDecoder(SupabaseProperties properties) {
        return SupabaseJwtDecoder.from(properties);
    }
}
