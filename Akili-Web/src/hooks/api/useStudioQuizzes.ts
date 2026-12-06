import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { supabase } from '@/integrations/supabase/client';
import { api } from '@/lib/api-client';
import { useAuth } from '@/contexts/AuthContext';
import { progressKey } from './useProgress';
import { AppError } from '@/lib/error-message';
import type { QuizOption, QuizResult, QuizResultRequest } from '@/lib/api/types';

/**
 * Quiz du Studio : tables public.quizzes / public.quiz_questions de l'équipe.
 * - génération : backend (`POST /api/studio/quizzes`) → workflow n8n « AkiliLM - Quiz Generation », qui applique
 *   les réglages de l'élève et écrit les tables ;
 * - lecture : supabase-js, la RLS limite à l'élève connecté ;
 * - correction + XP : backend (`POST /api/quiz-results`), qui relit les bonnes réponses en base.
 */

export interface StudioQuiz {
  id: string;
  notebookId: string;
  title: string;
  description: string | null;
  questionCount: number;
  createdAt: string;
}

export interface StudioQuizQuestion {
  id: string;
  number: number;
  prompt: string;
  type: string;
  options: QuizOption[];
  hint: string | null;
}

export const studioQuizzesKey = (notebookId?: string) => ['studio-quizzes', notebookId] as const;

const TRUE_FALSE: QuizOption[] = [
  { key: 'true', text: 'Vrai' },
  { key: 'false', text: 'Faux' },
];

/** Les options arrivent en jsonb `[{id, text}]` (parfois sérialisées en chaîne, ou en simple liste de textes). */
export const parseOptions = (raw: unknown, type: string): QuizOption[] => {
  let value = raw;
  if (typeof value === 'string') {
    try {
      value = JSON.parse(value);
    } catch {
      value = [];
    }
  }
  const options = Array.isArray(value)
    ? value
        .map((item, index): QuizOption | null => {
          if (typeof item === 'string') return { key: String.fromCharCode(97 + index), text: item };
          if (item && typeof item === 'object') {
            const o = item as Record<string, unknown>;
            const key = o.id ?? o.key ?? String.fromCharCode(97 + index);
            const text = o.text ?? o.label ?? o.value;
            return typeof text === 'string' ? { key: String(key), text } : null;
          }
          return null;
        })
        .filter((o): o is QuizOption => o !== null)
    : [];
  return options.length === 0 && type.toLowerCase().replace('-', '_') === 'true_false' ? TRUE_FALSE : options;
};

const toQuiz = (row: {
  id: string;
  notebook_id: string;
  title: string;
  description: string | null;
  total_questions: number;
  created_at: string;
}): StudioQuiz => ({
  id: row.id,
  notebookId: row.notebook_id,
  title: row.title,
  description: row.description,
  questionCount: row.total_questions,
  createdAt: row.created_at,
});

export const useStudioQuizzes = (notebookId: string | undefined) =>
  useQuery({
    queryKey: studioQuizzesKey(notebookId),
    enabled: !!notebookId,
    queryFn: async () => {
      const { data, error } = await supabase
        .from('quizzes')
        .select('id, notebook_id, title, description, total_questions, created_at')
        .eq('notebook_id', notebookId!)
        .order('created_at', { ascending: false });
      if (error) throw new AppError('Impossible de charger les quiz de ce cours.');
      return (data ?? []).map(toQuiz);
    },
  });

export const DEFAULT_QUIZ_QUESTIONS = Number(import.meta.env.VITE_QUIZ_QUESTION_COUNT) || 10;

/**
 * Demande un quiz au backend, qui vérifie que le cours appartient à l'élève puis appelle n8n.
 * Le workflow répond une fois le quiz enregistré : on reçoit directement son id.
 */
export const useGenerateStudioQuiz = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ notebookId, questionCount = DEFAULT_QUIZ_QUESTIONS }: { notebookId: string; questionCount?: number }) => {
      const created = await api.post<{ quizId: string; questionCount: number }>('/api/studio/quizzes', { notebookId, questionCount });
      return created.quizId ?? null;
    },
    onSuccess: (_id, { notebookId }) => queryClient.invalidateQueries({ queryKey: studioQuizzesKey(notebookId) }),
  });
};

export const useDeleteStudioQuiz = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (quiz: StudioQuiz) => {
      const { error } = await supabase.from('quizzes').delete().eq('id', quiz.id);
      if (error) throw new AppError('Impossible de supprimer ce quiz.');
    },
    onSuccess: (_v, quiz) => queryClient.invalidateQueries({ queryKey: studioQuizzesKey(quiz.notebookId) }),
  });
};

/** Quiz + questions, sans les bonnes réponses ni les explications (elles viennent de la correction du backend). */
export const useStudioQuiz = (quizId: string | undefined) =>
  useQuery({
    queryKey: ['studio-quiz', quizId],
    enabled: !!quizId,
    queryFn: async () => {
      const [{ data: quiz, error: quizError }, { data: rows, error: questionsError }] = await Promise.all([
        supabase.from('quizzes').select('id, notebook_id, title, description, total_questions, created_at').eq('id', quizId!).maybeSingle(),
        supabase
          .from('quiz_questions')
          .select('id, question_number, question_text, question_type, options, hint')
          .eq('quiz_id', quizId!)
          .order('question_number', { ascending: true }),
      ]);
      if (quizError || questionsError) throw new AppError('Impossible de charger le quiz.');
      if (!quiz) throw new AppError('Ce quiz est introuvable.');
      const questions: StudioQuizQuestion[] = (rows ?? []).map((row) => ({
        id: row.id,
        number: row.question_number,
        prompt: row.question_text,
        type: row.question_type ?? 'multiple_choice',
        options: parseOptions(row.options, row.question_type ?? 'multiple_choice'),
        hint: row.hint,
      }));
      return { quiz: toQuiz(quiz), questions };
    },
  });

export const useSubmitQuizResult = () => {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (request: QuizResultRequest) => api.post<QuizResult>('/api/quiz-results', request),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: progressKey(user?.id) }),
  });
};
