-- V4 — Quiz et séances de révision générés à partir des cours, tentatives et réponses.
-- notebook_id = public.notebooks.id (le cours) ; pas de clé étrangère : ce schéma appartient à Supabase.

CREATE TABLE quizzes (
    id           uuid         PRIMARY KEY,
    user_id      uuid         NOT NULL,
    notebook_id  uuid         NOT NULL,
    subject_code varchar(40)  REFERENCES subjects (code) ON UPDATE CASCADE ON DELETE SET NULL,
    title        varchar(200) NOT NULL,
    kind         varchar(20)  NOT NULL CHECK (kind IN ('SESSION', 'QUIZ')),
    generator    varchar(40)  NOT NULL,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_quizzes_user_notebook ON quizzes (user_id, notebook_id);
CREATE INDEX idx_quizzes_user_created ON quizzes (user_id, created_at DESC);

CREATE TABLE quiz_questions (
    id             uuid          PRIMARY KEY,
    quiz_id        uuid          NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    position       integer       NOT NULL,
    type           varchar(20)   NOT NULL CHECK (type IN ('MULTIPLE_CHOICE', 'TRUE_FALSE', 'SHORT_ANSWER')),
    prompt         varchar(2000) NOT NULL,
    correct_option varchar(10),
    hint           varchar(1000),
    explanation    varchar(2000),
    points         integer       NOT NULL DEFAULT 1,
    UNIQUE (quiz_id, position)
);

CREATE TABLE quiz_question_options (
    question_id uuid         NOT NULL REFERENCES quiz_questions (id) ON DELETE CASCADE,
    position    integer      NOT NULL,
    option_key  varchar(10)  NOT NULL,
    text        varchar(500) NOT NULL,
    PRIMARY KEY (question_id, position)
);

-- Réponses acceptées pour les questions ouvertes (comparées après normalisation).
CREATE TABLE quiz_question_answers (
    question_id uuid         NOT NULL REFERENCES quiz_questions (id) ON DELETE CASCADE,
    position    integer      NOT NULL,
    answer      varchar(300) NOT NULL,
    PRIMARY KEY (question_id, position)
);

CREATE TABLE quiz_attempts (
    id             uuid        PRIMARY KEY,
    quiz_id        uuid        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    user_id        uuid        NOT NULL,
    status         varchar(20) NOT NULL CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED')),
    started_at     timestamptz NOT NULL,
    completed_at   timestamptz,
    question_count integer     NOT NULL,
    correct_count  integer,
    score_percent  integer,
    xp_awarded     integer,
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_attempts_user_status ON quiz_attempts (user_id, status);
CREATE INDEX idx_attempts_user_completed ON quiz_attempts (user_id, completed_at DESC);
CREATE INDEX idx_attempts_quiz ON quiz_attempts (quiz_id);

CREATE TABLE attempt_answers (
    id          uuid          PRIMARY KEY,
    attempt_id  uuid          NOT NULL REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    question_id uuid          NOT NULL REFERENCES quiz_questions (id) ON DELETE CASCADE,
    answer      varchar(1000),
    correct     boolean       NOT NULL DEFAULT false,
    tries       integer       NOT NULL DEFAULT 0,
    hint_used   boolean       NOT NULL DEFAULT false,
    revealed    boolean       NOT NULL DEFAULT false,
    locked      boolean       NOT NULL DEFAULT false,
    answered_at timestamptz,
    UNIQUE (attempt_id, question_id)
);
