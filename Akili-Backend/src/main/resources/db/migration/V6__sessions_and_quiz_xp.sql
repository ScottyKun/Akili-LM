-- V6 — Les quiz du Studio vivent désormais dans les tables Supabase existantes (public.quizzes, quiz_questions,
-- quiz_attempts), générés par l'Edge Function generate-quiz + workflow n8n. Le backend ne garde que les
-- SÉANCES DE RÉVISION (générées et corrigées par lui) : les tables sont renommées pour lever toute ambiguïté.

DELETE FROM xp_events WHERE attempt_id IN (
    SELECT a.id FROM quiz_attempts a JOIN quizzes q ON q.id = a.quiz_id WHERE q.kind = 'QUIZ');
DELETE FROM quizzes WHERE kind = 'QUIZ';

ALTER TABLE quizzes DROP COLUMN kind;
ALTER TABLE quizzes RENAME TO revision_sessions;
ALTER INDEX idx_quizzes_user_notebook RENAME TO idx_revision_sessions_user_notebook;
ALTER INDEX idx_quizzes_user_created RENAME TO idx_revision_sessions_user_created;

ALTER TABLE quiz_questions RENAME TO session_questions;
ALTER TABLE session_questions RENAME COLUMN quiz_id TO session_id;
ALTER TABLE quiz_question_options RENAME TO session_question_options;
ALTER TABLE quiz_question_answers RENAME TO session_question_answers;

ALTER TABLE quiz_attempts RENAME TO session_attempts;
ALTER TABLE session_attempts RENAME COLUMN quiz_id TO session_id;
ALTER INDEX idx_attempts_user_status RENAME TO idx_session_attempts_user_status;
ALTER INDEX idx_attempts_user_completed RENAME TO idx_session_attempts_user_completed;
ALTER INDEX idx_attempts_quiz RENAME TO idx_session_attempts_session;

ALTER TABLE attempt_answers RENAME TO session_answers;

-- XP gagnés sur un quiz du Studio : référence vers public.quizzes.id (pas de clé étrangère, schéma Supabase).
ALTER TABLE xp_events ADD COLUMN quiz_id uuid;
CREATE INDEX idx_xp_events_user_quiz ON xp_events (user_id, quiz_id) WHERE quiz_id IS NOT NULL;

-- Email du compte (parent), recopié depuis le JWT pour la liste des élèves de l'administration.
ALTER TABLE student_profiles ADD COLUMN email varchar(320);

INSERT INTO game_rules (rule_key, value, description) VALUES
    ('MAX_REWARDED_COMPLETIONS_PER_DAY', 3,
     'Nombre de fois par jour où une même séance ou un même quiz rapporte des XP (au-delà : 0 XP)');
