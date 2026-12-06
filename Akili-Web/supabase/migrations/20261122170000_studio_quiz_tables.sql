-- Tables des quiz du Studio (générés par l'Edge Function generate-quiz + workflow n8n).
-- Elles EXISTENT DÉJÀ sur le projet Supabase hébergé : cette migration ne sert qu'à les recréer en local,
-- à l'identique (colonnes reprises du schéma réel). Si la table existe, rien n'est modifié (ni colonnes ni policies).

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'quizzes') THEN
        CREATE TABLE public.quizzes (
            id uuid NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
            notebook_id uuid NOT NULL REFERENCES public.notebooks (id) ON DELETE CASCADE,
            user_id uuid NOT NULL REFERENCES public.profiles (id) ON DELETE CASCADE,
            title character varying NOT NULL,
            description text,
            total_questions integer NOT NULL DEFAULT 10,
            created_at timestamp with time zone DEFAULT now(),
            updated_at timestamp with time zone DEFAULT now()
        );
        CREATE INDEX idx_quizzes_notebook ON public.quizzes (notebook_id);
        ALTER TABLE public.quizzes ENABLE ROW LEVEL SECURITY;
        CREATE POLICY "Users manage their quizzes" ON public.quizzes
            FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'quiz_questions') THEN
        CREATE TABLE public.quiz_questions (
            id uuid NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
            quiz_id uuid NOT NULL REFERENCES public.quizzes (id) ON DELETE CASCADE,
            question_number integer NOT NULL,
            question_text text NOT NULL,
            question_type character varying DEFAULT 'multiple_choice',
            options jsonb NOT NULL,
            correct_answer character varying NOT NULL,
            hint text,
            explanation text,
            image_url text,
            latex_content text,
            points integer DEFAULT 1,
            created_at timestamp with time zone DEFAULT now()
        );
        CREATE INDEX idx_quiz_questions_quiz ON public.quiz_questions (quiz_id);
        ALTER TABLE public.quiz_questions ENABLE ROW LEVEL SECURITY;
        CREATE POLICY "Users read questions of their quizzes" ON public.quiz_questions
            FOR SELECT USING (EXISTS (SELECT 1 FROM public.quizzes q WHERE q.id = quiz_id AND q.user_id = auth.uid()));
        CREATE POLICY "Users delete questions of their quizzes" ON public.quiz_questions
            FOR DELETE USING (EXISTS (SELECT 1 FROM public.quizzes q WHERE q.id = quiz_id AND q.user_id = auth.uid()));
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'quiz_attempts') THEN
        CREATE TABLE public.quiz_attempts (
            id uuid NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
            quiz_id uuid NOT NULL REFERENCES public.quizzes (id) ON DELETE CASCADE,
            user_id uuid NOT NULL REFERENCES public.profiles (id) ON DELETE CASCADE,
            status character varying DEFAULT 'in_progress',
            score integer DEFAULT 0,
            total_points integer DEFAULT 0,
            percentage numeric DEFAULT 0,
            answers jsonb DEFAULT '[]'::jsonb,
            started_at timestamp with time zone DEFAULT now(),
            completed_at timestamp with time zone,
            time_spent_seconds integer DEFAULT 0
        );
        CREATE INDEX idx_quiz_attempts_quiz_user ON public.quiz_attempts (quiz_id, user_id);
        ALTER TABLE public.quiz_attempts ENABLE ROW LEVEL SECURITY;
        CREATE POLICY "Users manage their quiz attempts" ON public.quiz_attempts
            FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
    END IF;
END $$;
