-- V11 — Adaptations pour les autres workflows n8n (résumé du cours, chat).
--
-- 1. adaptation_context accepte plusieurs sorties séparées par des virgules (« summary,title ») : un seul appel
--    pour un workflow qui produit plusieurs contenus (titre + résumé + questions d'exemple).
-- 2. record_generation : n8n trace lui-même les contenus qu'il produit sans passer par le backend (résumé, titre,
--    réponses du chat). SECURITY DEFINER : le rôle akili_n8n n'a toujours aucun accès direct aux tables.

CREATE OR REPLACE FUNCTION adaptation_context(p_user uuid, p_output_kind text, p_subject_code text DEFAULT NULL)
    RETURNS jsonb
    LANGUAGE sql STABLE
    SECURITY DEFINER
    SET search_path = akili, pg_temp
AS $$
    WITH kinds AS (
        SELECT array_agg(trim(k)) AS list FROM unnest(string_to_array(coalesce(p_output_kind, ''), ',')) AS k
        WHERE trim(k) <> ''
    ),
    profiles AS (
        SELECT * FROM active_adaptation_profiles(p_user)
    ),
    wanted AS (
        SELECT f.skill_key::text AS skill_key, 0 AS grp, f.sort_order AS so
        FROM adaptation_families f
        WHERE f.skill_key IS NOT NULL AND f.code IN (SELECT family_code FROM profiles)
        UNION ALL
        SELECT pr.skill_key, 1, pr.sort_order
        FROM profiles pr
        WHERE pr.skill_key IS NOT NULL
    ),
    skills AS (
        SELECT w.grp, w.so, s.skill_key, s.version,
               concat_ws(E'\n',
                   s.sections ->> 'common',
                   (SELECT string_agg(s.sections ->> k, E'\n' ORDER BY ord)
                    FROM unnest((SELECT list FROM kinds)) WITH ORDINALITY AS u(k, ord)
                    WHERE s.sections ? k),
                   (SELECT string_agg(e.value, E'\n' ORDER BY e.key)
                    FROM jsonb_each_text(s.sections) e
                    WHERE p_subject_code IS NOT NULL
                      AND e.key LIKE 'subject:%'
                      AND (p_subject_code = substr(e.key, 9) OR p_subject_code LIKE substr(e.key, 9) || '-%'))
               ) AS rules
        FROM wanted w
        JOIN ai_skills s ON s.skill_key = w.skill_key AND s.status = 'ACTIVE'
    ),
    params AS (
        SELECT ep.parameter_key, ep.scope,
               CASE ep.value_type
                   WHEN 'BOOL' THEN to_jsonb(ep.value::boolean)
                   WHEN 'INT' THEN to_jsonb(ep.value::integer)
                   ELSE to_jsonb(ep.value)
               END AS typed
        FROM effective_parameters(p_user) ep
    )
    SELECT jsonb_build_object(
        'enabled', EXISTS (SELECT 1 FROM profiles),
        'signature', coalesce((SELECT string_agg(skill_key || '@' || version, '+' ORDER BY grp, so, skill_key) FROM skills), ''),
        'system_fragment', coalesce((SELECT '## Règles de rédaction à appliquer' || E'\n'
                                            || string_agg(nullif(rules, ''), E'\n' ORDER BY grp, so, skill_key)
                                     FROM skills
                                     HAVING count(nullif(rules, '')) > 0), ''),
        'constraints', coalesce((SELECT jsonb_object_agg(parameter_key, typed) FROM params WHERE scope IN ('AI', 'BOTH')), '{}'::jsonb),
        'front', coalesce((SELECT jsonb_object_agg(parameter_key, typed) FROM params WHERE scope IN ('FRONT', 'BOTH')), '{}'::jsonb)
    );
$$;

-- Trace un contenu produit par n8n. Ignoré (sans erreur) si l'utilisateur n'a pas de profil élève.
CREATE FUNCTION record_generation(p_user uuid, p_content_type text, p_content_id text, p_signature text,
                                  p_attempts integer DEFAULT NULL)
    RETURNS void
    LANGUAGE sql VOLATILE
    SECURITY DEFINER
    SET search_path = akili, pg_temp
AS $$
    INSERT INTO generated_contents (user_id, content_type, content_id, signature, attempts)
    SELECT p_user, upper(p_content_type), p_content_id, coalesce(p_signature, ''), p_attempts
    WHERE EXISTS (SELECT 1 FROM student_profiles WHERE user_id = p_user)
    ON CONFLICT (content_type, content_id) DO UPDATE SET signature = excluded.signature, attempts = excluded.attempts,
                                                         created_at = now();
$$;

-- Les réponses du chat sont tracées par message : élargit les types autorisés.
ALTER TABLE generated_contents DROP CONSTRAINT generated_contents_content_type_check;
ALTER TABLE generated_contents ADD CONSTRAINT generated_contents_content_type_check
    CHECK (content_type IN ('QUIZ', 'SHEET', 'SUMMARY', 'SESSION', 'TITLE', 'CHAT'));
