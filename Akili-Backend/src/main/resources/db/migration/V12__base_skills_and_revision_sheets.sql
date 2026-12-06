-- V12 — Skills de format communs et fiches de révision.
--
-- 1. ai_skills.scope : un skill BASE est appliqué à TOUS les élèves pour les sorties où il a une section
--    (ex. « fiche-carte-mentale » : même présentation de fiche pour toute la classe). Les skills PROFILE restent
--    activés par le profil d'adaptation de l'élève et s'ajoutent après.
-- 2. revision_sheets : fiches générées par le workflow « AkiliLM - Fiches de revision ». Rangées dans le schéma
--    akili (non exposé) : le contenu complet (dont « additions », réservé à l'équipe) reste côté serveur ; l'élève
--    reçoit une version filtrée par le backend.

ALTER TABLE ai_skills ADD COLUMN scope varchar(8) NOT NULL DEFAULT 'PROFILE' CHECK (scope IN ('PROFILE', 'BASE'));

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
        -- Format commun : seulement s'il a une section pour une des sorties demandées.
        SELECT b.skill_key::text AS skill_key, -1 AS grp, 0 AS so
        FROM ai_skills b
        WHERE b.status = 'ACTIVE' AND b.scope = 'BASE'
          AND EXISTS (SELECT 1 FROM unnest((SELECT list FROM kinds)) AS u(k) WHERE b.sections ? u.k)
        UNION ALL
        SELECT f.skill_key::text, 0, f.sort_order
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
                   CASE WHEN s.scope = 'PROFILE' THEN s.sections ->> 'common' END,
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

CREATE TABLE revision_sheets (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid         NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    notebook_id uuid         NOT NULL,
    title       varchar(200) NOT NULL,
    content     jsonb        NOT NULL,
    created_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_revision_sheets_user_notebook ON revision_sheets (user_id, notebook_id, created_at DESC);
