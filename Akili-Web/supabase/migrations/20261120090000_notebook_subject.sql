-- Rattache un cours (notebook) à une matière du catalogue Akili.
-- Pas de clé étrangère : le catalogue (akili.subjects) est géré par le backend Spring Boot.
-- La RLS existante sur notebooks s'applique telle quelle (l'élève classe ses propres cours).

ALTER TABLE public.notebooks ADD COLUMN IF NOT EXISTS subject_code text;

CREATE INDEX IF NOT EXISTS idx_notebooks_user_subject ON public.notebooks (user_id, subject_code);

COMMENT ON COLUMN public.notebooks.subject_code IS
    'Code de matière du catalogue Akili (akili.subjects.code), null = cours non classé.';
