package com.akili.api.controllers;

import com.akili.api.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie la chaîne sécurité + résolution de l'utilisateur courant + format d'erreur,
 * sans base de données ni projet Supabase (le décodeur JWT est simulé).
 */
@WebMvcTest(MeController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "akili.cors.allowed-origins=http://localhost:8080")
class MeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsRequestWithoutToken() throws Exception {
        mvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsIdentityFromToken() throws Exception {
        UUID userId = UUID.randomUUID();

        mvc.perform(get("/api/me").with(jwt().jwt(token -> token
                        .subject(userId.toString())
                        .claim("email", "eleve@example.com")
                        .claim("role", "authenticated"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("eleve@example.com"))
                .andExpect(jsonPath("$.role").value("authenticated"))
                .andExpect(jsonPath("$.anonymous").value(false));
    }

    @Test
    void returnsProblemDetailWhenSubjectIsNotAUuid() throws Exception {
        mvc.perform(get("/api/me").with(jwt().jwt(token -> token.subject("not-a-uuid"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));
    }

    @Test
    void deniesPathsOutsideApi() throws Exception {
        mvc.perform(get("/internal").with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsCorsPreflightFromFrontendOrigin() throws Exception {
        mvc.perform(options("/api/me")
                        .header("Origin", "http://localhost:8080")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8080"));
    }

    @Test
    void rejectsCorsPreflightFromUnknownOrigin() throws Exception {
        mvc.perform(options("/api/me")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
