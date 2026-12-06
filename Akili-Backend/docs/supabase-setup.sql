-- ============================================================================
-- Akili — compte de service du backend Spring Boot (à exécuter UNE fois)
-- Où : Supabase Dashboard > SQL Editor, par un administrateur du projet.
-- Inutile en local avec `supabase start` (le backend utilise alors le rôle postgres).
-- ============================================================================

-- 1. Rôle dédié au backend : pas de clé anon, pas de service_role, pas de BYPASSRLS.
--    Remplacer le mot de passe par une valeur générée (gestionnaire de mots de passe).
CREATE ROLE akili_backend WITH LOGIN PASSWORD 'CHANGER_MOI' NOINHERIT;

-- 2. Schéma propre au backend, possédé par ce rôle : Flyway y crée ses tables
--    (et sa table d'historique flyway_schema_history).
CREATE SCHEMA IF NOT EXISTS akili AUTHORIZATION akili_backend;
REVOKE ALL ON SCHEMA akili FROM PUBLIC;

-- Le schéma `akili` n'est PAS exposé par l'API REST de Supabase (Dashboard > API > Exposed schemas
-- reste sur public) : le frontend n'y accède que via le backend. Ne pas l'ajouter à la liste.

-- 3. (Plus tard, seulement si un besoin est confirmé) lecture de tables Supabase existantes,
--    par exemple pour savoir quelles matières ont des cours importés :
-- GRANT USAGE ON SCHEMA public TO akili_backend;
-- GRANT SELECT ON public.notebooks, public.sources TO akili_backend;
-- Attention : la RLS de ces tables filtre sur auth.uid(), qui est nul pour ce rôle.
-- Il faudra une policy dédiée à akili_backend, ou une vue / fonction SECURITY DEFINER.

-- Connexion depuis le backend : Dashboard > Connect > « Session pooler » (port 5432).
--   utilisateur : akili_backend.<project-ref>
-- Le mode « Transaction pooler » (port 6543) impose d'ajouter prepareThreshold=0 à l'URL JDBC.

-- ============================================================================
-- 4. Lecture du paramétrage d'adaptation par n8n (à exécuter UNE fois, après le démarrage du backend
--    qui a créé les fonctions akili.adaptation_context / effective_parameters — migration V9).
--    n8n n'a besoin que d'une chose : appeler akili.adaptation_context(user_id, output_kind, subject_code).
--    La fonction est SECURITY DEFINER : ce rôle n'a aucun accès direct aux tables (ni troubles, ni élèves).
-- ============================================================================
-- CREATE ROLE akili_n8n WITH LOGIN PASSWORD 'CHANGER_MOI' NOINHERIT;
-- GRANT USAGE ON SCHEMA akili TO akili_n8n;
-- REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA akili FROM PUBLIC;
-- GRANT EXECUTE ON FUNCTION akili.adaptation_context(uuid, text, text) TO akili_n8n;
-- (étape 4, après la migration V11) traçage des contenus produits par n8n :
-- GRANT EXECUTE ON FUNCTION akili.record_generation(uuid, text, text, text, integer) TO akili_n8n;
--
-- Exemple d'appel depuis un nœud Postgres de n8n :
--   SELECT akili.adaptation_context($1::uuid, 'quiz', $2) AS ctx;
-- Réponse : {"enabled", "signature", "system_fragment", "constraints", "front"}.
