package com.akili.api.integration;

import com.akili.api.security.SupabaseAuthoritiesConverter;
import com.akili.api.services.session.generation.SessionGenerator;
import com.akili.api.services.supabase.SupabaseDataClient;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Base des tests d'intégration : application complète sur un vrai PostgreSQL (migrations Flyway comprises).
 * <ul>
 *   <li>par défaut, un conteneur PostgreSQL 16 est lancé (Docker requis, comme en CI) ;</li>
 *   <li>sans Docker, pointer une base vide avec {@code AKILI_TEST_DB_URL} (+ {@code AKILI_TEST_DB_USER} / {@code AKILI_TEST_DB_PASSWORD}).</li>
 * </ul>
 * Supabase (cours, quiz du Studio) et le générateur de questions sont simulés.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestSupport {

    private static final String EXTERNAL_DB = System.getenv("AKILI_TEST_DB_URL");
    private static final PostgreSQLContainer POSTGRES = EXTERNAL_DB == null ? startContainer() : null;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @MockitoBean
    protected SupabaseDataClient supabase;

    @MockitoBean
    protected SessionGenerator generator;

    private static PostgreSQLContainer startContainer() {
        PostgreSQLContainer container = new PostgreSQLContainer("postgres:16-alpine");
        container.start();
        return container;
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        if (POSTGRES != null) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        } else {
            registry.add("spring.datasource.url", () -> EXTERNAL_DB);
            registry.add("spring.datasource.username", () -> envOr("AKILI_TEST_DB_USER", "postgres"));
            registry.add("spring.datasource.password", () -> envOr("AKILI_TEST_DB_PASSWORD", "postgres"));
        }
        registry.add("akili.supabase.url", () -> "http://127.0.0.1:54321");
        registry.add("akili.supabase.publishable-key", () -> "sb_publishable_test");
    }

    @BeforeEach
    void cleanStudentData() {
        jdbc.execute("""
                truncate akili.xp_events, akili.session_answers, akili.session_attempts, akili.session_question_answers,
                         akili.session_question_options, akili.session_questions, akili.revision_sessions, akili.consents,
                         akili.student_subjects, akili.student_profiles cascade""");
    }

    /** JWT d'élève tel que Supabase l'émet (sub, email, user_metadata saisi à l'inscription). */
    protected static RequestPostProcessor student(UUID id, Map<String, Object> metadata) {
        return student(id, emailOf(id), metadata);
    }

    /** Email du compte de test : unique par élève, comme dans Supabase. */
    protected static String emailOf(UUID id) {
        return "parent-" + id + "@example.com";
    }

    protected static RequestPostProcessor student(UUID id, String email, Map<String, Object> metadata) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt.subject(id.toString())
                        .claim("email", email)
                        .claim("role", "authenticated")
                        .claim("user_metadata", metadata)
                        .claim("app_metadata", Map.of()))
                .authorities(new SupabaseAuthoritiesConverter());
    }

    protected static RequestPostProcessor student(UUID id) {
        return student(id, Map.of("first_name", "Mathéo", "grade", "4e"));
    }

    protected static RequestPostProcessor admin() {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt.subject(UUID.randomUUID().toString())
                        .claim("role", "authenticated")
                        .claim("app_metadata", Map.of("roles", List.of("admin"))))
                .authorities(new SupabaseAuthoritiesConverter());
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null ? fallback : value;
    }
}
