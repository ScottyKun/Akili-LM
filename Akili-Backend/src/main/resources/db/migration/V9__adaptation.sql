-- V9 — Adaptations pédagogiques (dys, TDAH) : catalogue, paramétrage par élève, skills versionnés.
--
-- Principe : les skills (règles de rédaction envoyées au modèle) changent le CONTENU ; les paramètres FRONT
-- changent l'AFFICHAGE. Une seule source de vérité pour la configuration d'un élève :
-- akili.effective_parameters(user_id), lue par le backend ET par n8n (via akili.adaptation_context).
-- Les valeurs de paramètre sont stockées en texte ('true', '115', 'andika') et typées par value_type.

-- 1. Catalogue ---------------------------------------------------------------------------------------

CREATE TABLE adaptation_families (
    code       varchar(30) PRIMARY KEY,
    label      varchar(80) NOT NULL,
    skill_key  varchar(60),
    sort_order integer     NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE adaptation_profiles (
    code        varchar(30)  PRIMARY KEY,
    family_code varchar(30)  NOT NULL REFERENCES adaptation_families (code) ON UPDATE CASCADE,
    label       varchar(80)  NOT NULL,
    description varchar(255),
    skill_key   varchar(60),
    sort_order  integer      NOT NULL DEFAULT 0,
    active      boolean      NOT NULL DEFAULT true,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

-- scope : FRONT (affichage), AI (règles du modèle), BOTH (les deux, ex. nombre de choix d'un QCM).
-- merge_strategy : comment combiner les valeurs de plusieurs troubles cochés (la plus protectrice gagne).
--   OR  : vrai l'emporte · AND : faux l'emporte · MIN / MAX : plus petite / plus grande valeur
--   (pour un ENUM, MIN / MAX portent sur la position dans allowed_values).
CREATE TABLE adaptation_parameters (
    key              varchar(40)  PRIMARY KEY,
    label            varchar(80)  NOT NULL,
    description      varchar(255),
    scope            varchar(5)   NOT NULL CHECK (scope IN ('FRONT', 'AI', 'BOTH')),
    value_type       varchar(5)   NOT NULL CHECK (value_type IN ('BOOL', 'INT', 'ENUM')),
    allowed_values   text[],
    min_value        integer,
    max_value        integer,
    default_value    varchar(40)  NOT NULL,
    merge_strategy   varchar(3)   NOT NULL CHECK (merge_strategy IN ('OR', 'AND', 'MIN', 'MAX')),
    student_editable boolean      NOT NULL DEFAULT false,
    teacher_settable boolean      NOT NULL DEFAULT true,
    sort_order       integer      NOT NULL DEFAULT 0,
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now(),
    CHECK (value_type <> 'ENUM' OR allowed_values IS NOT NULL)
);

CREATE TABLE family_parameter_defaults (
    family_code   varchar(30) NOT NULL REFERENCES adaptation_families (code) ON UPDATE CASCADE ON DELETE CASCADE,
    parameter_key varchar(40) NOT NULL REFERENCES adaptation_parameters (key) ON UPDATE CASCADE ON DELETE CASCADE,
    value         varchar(40) NOT NULL,
    PRIMARY KEY (family_code, parameter_key)
);

CREATE TABLE profile_parameter_defaults (
    profile_code  varchar(30) NOT NULL REFERENCES adaptation_profiles (code) ON UPDATE CASCADE ON DELETE CASCADE,
    parameter_key varchar(40) NOT NULL REFERENCES adaptation_parameters (key) ON UPDATE CASCADE ON DELETE CASCADE,
    value         varchar(40) NOT NULL,
    PRIMARY KEY (profile_code, parameter_key)
);

-- 2. Établissement et élève --------------------------------------------------------------------------

-- Interrupteur général et profils autorisés (NULL = tous) par établissement. Absence de ligne = tout autorisé.
CREATE TABLE establishment_adaptation_settings (
    establishment_id      uuid        PRIMARY KEY REFERENCES establishments (id) ON DELETE CASCADE,
    ai_adaptation_enabled boolean     NOT NULL DEFAULT true,
    allowed_profiles      text[],
    updated_at            timestamptz NOT NULL DEFAULT now()
);

-- Le « oui / non » : applique-t-on les adaptations à cet élève. Saisi par un enseignant spécialisé.
CREATE TABLE student_adaptations (
    user_id    uuid        PRIMARY KEY REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    enabled    boolean     NOT NULL DEFAULT false,
    updated_by uuid,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE student_adaptation_profiles (
    user_id      uuid        NOT NULL REFERENCES student_adaptations (user_id) ON DELETE CASCADE,
    profile_code varchar(30) NOT NULL REFERENCES adaptation_profiles (code) ON UPDATE CASCADE ON DELETE CASCADE,
    PRIMARY KEY (user_id, profile_code)
);

-- Réglages fins. TEACHER : pré-réglage de l'enseignant (ignoré si l'adaptation est désactivée).
-- STUDENT : choix de l'élève, seulement pour les paramètres student_editable (police, taille…), pour tous les élèves.
CREATE TABLE student_parameter_overrides (
    user_id       uuid        NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    parameter_key varchar(40) NOT NULL REFERENCES adaptation_parameters (key) ON UPDATE CASCADE ON DELETE CASCADE,
    set_by        varchar(7)  NOT NULL CHECK (set_by IN ('TEACHER', 'STUDENT')),
    value         varchar(40) NOT NULL,
    updated_at    timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, parameter_key, set_by)
);

-- Journal : qui a changé quoi et quand (état complet après modification).
CREATE TABLE student_adaptation_history (
    id               uuid         PRIMARY KEY,
    user_id          uuid         NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    changed_by       uuid         NOT NULL,
    changed_by_email varchar(320),
    changed_at       timestamptz  NOT NULL DEFAULT now(),
    snapshot         jsonb        NOT NULL
);

CREATE INDEX idx_student_adaptation_history_user ON student_adaptation_history (user_id, changed_at DESC);

-- 3. Skills ------------------------------------------------------------------------------------------
-- Source : src/main/resources/skills/*.md, recopiés par la migration Java SkillSyncMigration (bean Spring).
-- Une nouvelle version est créée quand le contenu d'un fichier change ; l'ancienne passe en ARCHIVED.
-- sections : {"common": "...", "summary": "...", "quiz": "...", "subject:francais": "..."}.
CREATE TABLE ai_skills (
    id             uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    skill_key      varchar(60)  NOT NULL,
    version        integer      NOT NULL,
    title          varchar(120) NOT NULL,
    content        text         NOT NULL,
    sections       jsonb        NOT NULL,
    content_sha256 char(64)     NOT NULL,
    status         varchar(8)   NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    validated_by   varchar(80),
    created_at     timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (skill_key, version)
);

CREATE UNIQUE INDEX uq_ai_skills_active ON ai_skills (skill_key) WHERE status = 'ACTIVE';

-- 4. Données initiales -------------------------------------------------------------------------------

INSERT INTO adaptation_families (code, label, skill_key, sort_order) VALUES
    ('DYS',  'Troubles dys', 'dys-famille',  1),
    ('TDAH', 'TDAH',         'tdah-famille', 2);

INSERT INTO adaptation_profiles (code, family_code, label, description, skill_key, sort_order) VALUES
    ('DYSLEXIE',        'DYS',  'Dyslexie',        'Lecture',                       'dys-dyslexie',        1),
    ('DYSORTHOGRAPHIE', 'DYS',  'Dysorthographie', 'Orthographe',                   'dys-dysorthographie', 2),
    ('DYSCALCULIE',     'DYS',  'Dyscalculie',     'Nombres et calcul',             'dys-dyscalculie',     3),
    ('DYSPRAXIE',       'DYS',  'Dyspraxie',       'Gestes, repérage dans l''espace', 'dys-dyspraxie',     4),
    ('DYSPHASIE',       'DYS',  'Dysphasie',       'Langage oral',                  'dys-dysphasie',       5),
    ('DYSGRAPHIE',      'DYS',  'Dysgraphie',      'Écriture manuscrite',           'dys-dysgraphie',      6),
    ('TDAH',            'TDAH', 'TDAH',            'Attention, hyperactivité',      NULL,                  1);

INSERT INTO adaptation_parameters
    (key, label, description, scope, value_type, allowed_values, min_value, max_value, default_value,
     merge_strategy, student_editable, teacher_settable, sort_order) VALUES
    ('font_family',         'Police',                         NULL, 'FRONT', 'ENUM', ARRAY['system', 'lexend', 'andika', 'opendyslexic'], NULL, NULL, 'system', 'MAX', true,  true,  10),
    ('font_scale',          'Taille du texte',                'En pourcentage de la taille normale', 'FRONT', 'INT', NULL, 100, 160, '100', 'MAX', true, true, 20),
    ('line_height',         'Interligne',                     NULL, 'FRONT', 'ENUM', ARRAY['normal', 'large', 'very_large'], NULL, NULL, 'normal', 'MAX', true, true, 30),
    ('letter_spacing',      'Espacement des lettres',         NULL, 'FRONT', 'ENUM', ARRAY['normal', 'large', 'very_large'], NULL, NULL, 'normal', 'MAX', true, true, 40),
    ('word_by_word',        'Lecture mot à mot',              'Bouton pour lire un texte un mot après l''autre', 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', true, true, 50),
    ('word_by_word_speed',  'Vitesse de lecture mot à mot',   'Mots par minute', 'FRONT', 'INT', NULL, 40, 200, '80', 'MIN', true, true, 60),
    ('line_highlight',      'Règle de lecture',               'Surligne la ligne survolée ou touchée', 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', true, true, 70),
    ('key_terms_highlight', 'Surligner les mots importants',  NULL, 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', true, true, 80),
    ('text_to_speech',      'Lecture à voix haute',           'Synthèse vocale du navigateur', 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', true, true, 90),
    ('one_block_at_a_time', 'Un bloc à la fois',              'Affiche les étapes une par une', 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', true, true, 100),
    ('number_color_code',   'Couleurs des chiffres',          'Chaque chiffre prend la couleur de son rang', 'FRONT', 'BOOL', NULL, NULL, NULL, 'false', 'OR', false, true, 110),
    ('quiz_timer',          'Minuteur des quiz',              NULL, 'BOTH', 'BOOL', NULL, NULL, NULL, 'true', 'AND', false, true, 120),
    ('max_options',         'Nombre de choix maximum (QCM)',  NULL, 'BOTH', 'INT', NULL, 2, 4, '4', 'MIN', false, true, 130),
    ('quiz_question_count', 'Questions par quiz',             NULL, 'BOTH', 'INT', NULL, 3, 20, '10', 'MIN', false, true, 140),
    ('allow_true_false',    'Questions Vrai / Faux',          NULL, 'AI', 'BOOL', NULL, NULL, NULL, 'true', 'AND', false, true, 150),
    ('max_sentence_words',  'Mots par phrase maximum',        NULL, 'AI', 'INT', NULL, 8, 30, '25', 'MIN', false, true, 160);

INSERT INTO family_parameter_defaults (family_code, parameter_key, value) VALUES
    ('DYS',  'font_family',         'andika'),
    ('DYS',  'font_scale',          '115'),
    ('DYS',  'line_height',         'large'),
    ('DYS',  'key_terms_highlight', 'true'),
    ('DYS',  'number_color_code',   'true'),
    ('DYS',  'quiz_timer',          'false'),
    ('DYS',  'max_sentence_words',  '18'),
    ('TDAH', 'one_block_at_a_time', 'true'),
    ('TDAH', 'key_terms_highlight', 'true'),
    ('TDAH', 'quiz_timer',          'false'),
    ('TDAH', 'quiz_question_count', '5'),
    ('TDAH', 'max_sentence_words',  '15');

INSERT INTO profile_parameter_defaults (profile_code, parameter_key, value) VALUES
    ('DYSLEXIE',    'letter_spacing',      'large'),
    ('DYSLEXIE',    'word_by_word',        'true'),
    ('DYSLEXIE',    'line_highlight',      'true'),
    ('DYSLEXIE',    'text_to_speech',      'true'),
    ('DYSLEXIE',    'allow_true_false',    'false'),
    ('DYSLEXIE',    'max_sentence_words',  '12'),
    ('DYSPRAXIE',   'line_highlight',      'true'),
    ('DYSPRAXIE',   'one_block_at_a_time', 'true'),
    ('DYSPRAXIE',   'max_options',         '3'),
    ('DYSPHASIE',   'word_by_word',        'true'),
    ('DYSPHASIE',   'one_block_at_a_time', 'true'),
    ('DYSPHASIE',   'text_to_speech',      'true'),
    ('DYSPHASIE',   'max_sentence_words',  '12');

-- 5. Résolution --------------------------------------------------------------------------------------

-- Troubles pris en compte pour un élève : adaptation activée (élève ET établissement), profil actif et autorisé.
CREATE FUNCTION active_adaptation_profiles(p_user uuid)
    RETURNS TABLE (code text, family_code text, skill_key text, sort_order integer)
    LANGUAGE sql STABLE
    SET search_path = akili, pg_temp
AS $$
    SELECT ap.code::text, ap.family_code::text, ap.skill_key::text, ap.sort_order
    FROM student_adaptations sa
    JOIN student_profiles sp ON sp.user_id = sa.user_id
    LEFT JOIN establishment_adaptation_settings es ON es.establishment_id = sp.establishment_id
    JOIN student_adaptation_profiles sap ON sap.user_id = sa.user_id
    JOIN adaptation_profiles ap ON ap.code = sap.profile_code AND ap.active
    WHERE sa.user_id = p_user
      AND sa.enabled
      AND coalesce(es.ai_adaptation_enabled, true)
      AND (es.allowed_profiles IS NULL OR ap.code = ANY (es.allowed_profiles));
$$;

-- Valeur finale de chaque paramètre, avec sa provenance. Ordre de résolution :
--   défaut < famille et troubles (fusionnés, la valeur la plus protectrice gagne) < enseignant < élève.
-- Les réglages STUDENT s'appliquent à tous les élèves, adaptés ou non (police, taille… pour tout le monde).
CREATE FUNCTION effective_parameters(p_user uuid)
    RETURNS TABLE (parameter_key text, value text, value_type text, source text, scope text, student_editable boolean)
    LANGUAGE sql STABLE
    SET search_path = akili, pg_temp
AS $$
    WITH profiles AS (
        SELECT * FROM active_adaptation_profiles(p_user)
    ),
    needs AS (
        SELECT d.parameter_key, d.value, 'FAMILY:' || d.family_code AS src
        FROM family_parameter_defaults d
        WHERE d.family_code IN (SELECT family_code FROM profiles)
        UNION ALL
        SELECT d.parameter_key, d.value, 'PROFILE:' || d.profile_code
        FROM profile_parameter_defaults d
        WHERE d.profile_code IN (SELECT code FROM profiles)
    ),
    ranked AS (
        SELECT n.parameter_key, n.value, n.src, p.merge_strategy,
               CASE p.value_type
                   WHEN 'BOOL' THEN CASE WHEN n.value = 'true' THEN 1 ELSE 0 END
                   WHEN 'INT' THEN n.value::numeric
                   ELSE array_position(p.allowed_values, n.value::text)
               END AS rank
        FROM needs n
        JOIN adaptation_parameters p ON p.key = n.parameter_key
    ),
    merged AS (
        SELECT DISTINCT ON (parameter_key) parameter_key, value, src
        FROM ranked
        ORDER BY parameter_key,
                 CASE WHEN merge_strategy IN ('OR', 'MAX') THEN -rank ELSE rank END,
                 src
    ),
    teacher AS (
        SELECT o.parameter_key, o.value
        FROM student_parameter_overrides o
        JOIN student_adaptations sa ON sa.user_id = o.user_id AND sa.enabled
        WHERE o.user_id = p_user AND o.set_by = 'TEACHER'
    ),
    student AS (
        SELECT o.parameter_key, o.value
        FROM student_parameter_overrides o
        JOIN adaptation_parameters p ON p.key = o.parameter_key AND p.student_editable
        WHERE o.user_id = p_user AND o.set_by = 'STUDENT'
    )
    SELECT p.key::text,
           coalesce(st.value, t.value, m.value, p.default_value)::text,
           p.value_type::text,
           CASE WHEN st.value IS NOT NULL THEN 'STUDENT'
                WHEN t.value IS NOT NULL THEN 'TEACHER'
                WHEN m.value IS NOT NULL THEN m.src
                ELSE 'DEFAULT' END,
           p.scope::text,
           p.student_editable
    FROM adaptation_parameters p
    LEFT JOIN merged m ON m.parameter_key = p.key
    LEFT JOIN teacher t ON t.parameter_key = p.key
    LEFT JOIN student st ON st.parameter_key = p.key
    ORDER BY p.sort_order, p.key;
$$;

-- Contexte prêt à l'emploi pour un workflow n8n (sous-workflow Resolve Adaptation) :
--   enabled, signature (« dys-famille@3+dys-dyslexie@2 »), system_fragment (règles à ajouter au prompt),
--   constraints (paramètres AI / BOTH typés), front (paramètres FRONT / BOTH typés).
-- p_output_kind : title | summary | chat | quiz | sheet | session | podcast.
-- p_subject_code : code de la matière du cours (notebooks.subject_code), pour les sections « Matière : … ».
-- Le fragment ne contient ni nom d'élève ni libellé de trouble : seulement des règles.
CREATE FUNCTION adaptation_context(p_user uuid, p_output_kind text, p_subject_code text DEFAULT NULL)
    RETURNS jsonb
    LANGUAGE sql STABLE
    SECURITY DEFINER
    SET search_path = akili, pg_temp
AS $$
    WITH profiles AS (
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
                   s.sections ->> p_output_kind,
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
