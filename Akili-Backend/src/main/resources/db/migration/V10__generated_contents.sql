-- V10 — Traçabilité des contenus générés par l'IA (quiz, fiches, résumés, séances, titres).
-- La signature (« dys-famille@1+dys-dyslexie@1 ») dit quelles versions de skills ont servi. Elle est gardée ici,
-- dans le schéma akili (non exposé), et pas dans public.quizzes : un élève qui lit ses quiz ne doit pas pouvoir
-- en déduire qu'il reçoit une adaptation. Signature vide = contenu standard.
CREATE TABLE generated_contents (
    id           uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      uuid         NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    content_type varchar(10)  NOT NULL CHECK (content_type IN ('QUIZ', 'SHEET', 'SUMMARY', 'SESSION', 'TITLE')),
    content_id   varchar(64)  NOT NULL,
    signature    varchar(400) NOT NULL DEFAULT '',
    attempts     smallint,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (content_type, content_id)
);

CREATE INDEX idx_generated_contents_user ON generated_contents (user_id, content_type, created_at DESC);
