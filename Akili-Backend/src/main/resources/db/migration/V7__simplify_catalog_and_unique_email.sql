-- V7 — Catalogue simplifié et email élève unique.
--  * Classe : le code suffit (« 6e », « Terminale ») ; le libellé et le cycle disparaissent.
--  * Matière : le code devient technique (généré par le backend à partir du libellé) ; le libellé est unique.
--  * Élève : un email ne peut appartenir qu'à un seul profil.

-- 1. Classes ---------------------------------------------------------------------------------------
-- Le libellé devient le code (terminale → Terminale). Les clés étrangères (grade_subjects, student_profiles)
-- suivent grâce à ON UPDATE CASCADE. Un libellé incompatible avec le nouveau format garde l'ancien code.
ALTER TABLE grades DROP CONSTRAINT IF EXISTS grades_code_check;

UPDATE grades g
SET code = trim(g.label)
WHERE trim(g.label) <> g.code
  AND char_length(trim(g.label)) <= 20
  AND trim(g.label) ~ '^[[:alnum:]]([[:alnum:] -]{0,18}[[:alnum:]])?$'
  AND NOT EXISTS (SELECT 1 FROM grades o WHERE o.code <> g.code AND lower(o.code) = lower(trim(g.label)));

ALTER TABLE grades
    ADD CONSTRAINT grades_code_check CHECK (code ~ '^[[:alnum:]]([[:alnum:] -]{0,18}[[:alnum:]])?$');
ALTER TABLE grades DROP COLUMN label;
ALTER TABLE grades DROP COLUMN cycle_label;

-- « 6E » et « 6e » désigneraient la même classe.
CREATE UNIQUE INDEX uq_grades_code_ci ON grades (lower(code));

-- 2. Matières : deux matières ne peuvent pas porter le même libellé --------------------------------
CREATE UNIQUE INDEX uq_subjects_label_ci ON subjects (lower(label));

-- 3. Email élève unique ------------------------------------------------------------------------------
-- Supabase garantit déjà un email par compte : un doublon ne peut venir que d'un compte supprimé puis recréé.
-- On garde l'email sur le profil le plus récent.
UPDATE student_profiles p
SET email = NULL
WHERE p.email IS NOT NULL
  AND EXISTS (SELECT 1
              FROM student_profiles o
              WHERE lower(o.email) = lower(p.email)
                AND (o.updated_at > p.updated_at OR (o.updated_at = p.updated_at AND o.user_id > p.user_id)));

CREATE UNIQUE INDEX uq_student_profiles_email_ci ON student_profiles (lower(email));
