-- V1 — initialisation du schéma propre au backend.
-- Le schéma `akili` est créé par Flyway (spring.flyway.create-schemas) ou à l'avance par
-- l'administrateur de la BD (voir backend/docs/supabase-setup.sql).
-- Règle : les tables Supabase (public.*) ne sont JAMAIS modifiées depuis ce dossier.

COMMENT ON SCHEMA akili IS
    'Tables métier du backend Spring Boot Akili (profils élève, XP, quiz). Géré par Flyway, ne pas modifier à la main.';
