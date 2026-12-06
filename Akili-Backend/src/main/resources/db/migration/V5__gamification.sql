-- V5 — Gamification : niveaux, règles du jeu (barème XP), journal des points.

CREATE TABLE levels (
    level        integer     PRIMARY KEY CHECK (level >= 1),
    title        varchar(60) NOT NULL,
    xp_threshold integer     NOT NULL UNIQUE CHECK (xp_threshold >= 0)
);

-- Barème modifiable sans redéploiement (PUT /api/admin/gamification/rules/{key}).
CREATE TABLE game_rules (
    rule_key    varchar(50)  PRIMARY KEY,
    value       integer      NOT NULL CHECK (value >= 0),
    description varchar(255) NOT NULL,
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

-- Journal des XP : chaque gain (ou correction admin) est une ligne. Le total est une somme,
-- jamais un compteur modifiable directement : on peut toujours expliquer d'où vient un score.
CREATE TABLE xp_events (
    id           uuid         PRIMARY KEY,
    user_id      uuid         NOT NULL,
    amount       integer      NOT NULL,
    reason       varchar(40)  NOT NULL,
    subject_code varchar(40)  REFERENCES subjects (code) ON UPDATE CASCADE ON DELETE SET NULL,
    attempt_id   uuid         REFERENCES quiz_attempts (id) ON DELETE SET NULL,
    note         varchar(255),
    created_at   timestamptz  NOT NULL DEFAULT now()
);

CREATE INDEX idx_xp_events_user_created ON xp_events (user_id, created_at DESC);

INSERT INTO levels (level, title, xp_threshold) VALUES
    (1,  'Curieux',      0),
    (2,  'Apprenti',     100),
    (3,  'Explorateur',  250),
    (4,  'Chercheur',    450),
    (5,  'Bâtisseur',    700),
    (6,  'Stratège',     1000),
    (7,  'Expert',       1400),
    (8,  'Virtuose',     1900),
    (9,  'Érudit',       2500),
    (10, 'Maître',       3200);

INSERT INTO game_rules (rule_key, value, description) VALUES
    ('QUESTION_CORRECT',       10, 'XP pour une bonne réponse du premier coup'),
    ('QUESTION_CORRECT_RETRY', 5,  'XP pour une bonne réponse après un ou plusieurs essais'),
    ('HINT_PENALTY',           3,  'XP retirés à la question quand l''indice a été consulté'),
    ('ATTEMPT_COMPLETED',      20, 'Bonus pour une séance ou un quiz terminé'),
    ('PERFECT_BONUS',          30, 'Bonus quand toutes les réponses sont justes du premier coup'),
    ('DAILY_STREAK_BONUS',     15, 'Bonus pour la première séance terminée de la journée'),
    ('REPLAY_PERCENT',         50, 'Pourcentage des XP accordés quand on refait un quiz déjà terminé'),
    ('SESSION_MAX_TRIES',      3,  'Nombre d''essais par question en séance avant affichage de la réponse'),
    ('DAILY_GENERATION_LIMIT', 30, 'Nombre maximum de séances ou quiz générés par élève et par jour');
