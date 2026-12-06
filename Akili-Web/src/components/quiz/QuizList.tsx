import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog';
import { ListChecks, Loader2, Play, Sparkles, Trash2 } from 'lucide-react';
import { errorMessage } from '@/lib/error-message';
import { SESSION_UNAVAILABLE, useDeleteSession, useGenerateSession, useSessionAvailability, useSessions } from '@/hooks/api/useSessions';
import ComingSoonBadge from '@/components/session/ComingSoonBadge';
import { ApiError } from '@/lib/api-client';
import { useQueryClient } from '@tanstack/react-query';
import { useDeleteStudioQuiz, useGenerateStudioQuiz, useStudioQuizzes } from '@/hooks/api/useStudioQuizzes';

interface QuizListProps {
  notebookId: string;
}

const formatDate = (value: string) => new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });

const ConfirmDelete = ({ title, description, onConfirm }: { title: string; description: string; onConfirm: () => void }) => (
  <AlertDialog>
    <AlertDialogTrigger asChild>
      <button type="button" aria-label="Supprimer" className="flex h-8 w-8 items-center justify-center rounded-full text-muted-foreground hover:bg-destructive/10 hover:text-destructive">
        <Trash2 className="h-3.5 w-3.5" />
      </button>
    </AlertDialogTrigger>
    <AlertDialogContent>
      <AlertDialogHeader>
        <AlertDialogTitle>Supprimer « {title} » ?</AlertDialogTitle>
        <AlertDialogDescription>{description}</AlertDialogDescription>
      </AlertDialogHeader>
      <AlertDialogFooter>
        <AlertDialogCancel>Annuler</AlertDialogCancel>
        <AlertDialogAction onClick={onConfirm} className="bg-destructive hover:bg-destructive/90">
          Supprimer
        </AlertDialogAction>
      </AlertDialogFooter>
    </AlertDialogContent>
  </AlertDialog>
);

/**
 * Studio du cours :
 * - séances de révision : générées et corrigées par le backend (IA locale), une question à la fois ;
 * - quiz : générés par le workflow de l'équipe (Edge Function generate-quiz), corrigés par le backend.
 */
export const QuizList: React.FC<QuizListProps> = ({ notebookId }) => {
  const navigate = useNavigate();
  const sessions = useSessions(notebookId);
  const quizzes = useStudioQuizzes(notebookId);
  const generateSession = useGenerateSession();
  const generateQuiz = useGenerateStudioQuiz();
  const removeSession = useDeleteSession();
  const removeQuiz = useDeleteStudioQuiz();
  const [pending, setPending] = useState<'session' | 'quiz' | null>(null);
  const queryClient = useQueryClient();
  const { data: sessionsAvailable = true } = useSessionAvailability();

  const startSession = () => {
    if (!sessionsAvailable) {
      toast('Les séances de révision arrivent bientôt. Tu peux déjà t’entraîner avec un quiz.');
      return;
    }
    setPending('session');
    generateSession.mutate(
      { notebookId },
      {
        onSuccess: (session) => navigate(`/session/${session.id}`),
        onError: (e) => {
          if (e instanceof ApiError && e.code === SESSION_UNAVAILABLE) {
            queryClient.invalidateQueries({ queryKey: ['sessions', 'availability'] });
            toast(errorMessage(e));
          } else toast.error(errorMessage(e));
        },
        onSettled: () => setPending(null),
      },
    );
  };

  const startQuiz = () => {
    setPending('quiz');
    generateQuiz.mutate(
      { notebookId },
      {
        onSuccess: (quizId) => {
          if (quizId) navigate(`/notebook/${notebookId}/quiz/${quizId}`);
          else toast.success('Le quiz est en préparation, il apparaîtra dans la liste dans un instant.');
        },
        onError: (e) => toast.error(errorMessage(e)),
        onSettled: () => setPending(null),
      },
    );
  };

  const sessionList = sessions.data ?? [];
  const quizList = quizzes.data ?? [];

  return (
    <div className="space-y-5">
      <div className="grid grid-cols-2 gap-2">
        <button
          type="button"
          onClick={startSession}
          disabled={!!pending}
          aria-disabled={!sessionsAvailable}
          className={
            sessionsAvailable
              ? 'flex items-center justify-center gap-2 rounded-full bg-primary px-3 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-60'
              : 'flex items-center justify-center gap-2 rounded-full bg-secondary px-3 py-2.5 text-sm font-semibold text-muted-foreground'
          }
        >
          {pending === 'session' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}
          Réviser
          {!sessionsAvailable && <ComingSoonBadge />}
        </button>
        <button
          type="button"
          onClick={startQuiz}
          disabled={!!pending}
          className="flex items-center justify-center gap-2 rounded-full bg-secondary px-3 py-2.5 text-sm font-semibold text-foreground disabled:opacity-60"
        >
          {pending === 'quiz' ? <Loader2 className="h-4 w-4 animate-spin" /> : <ListChecks className="h-4 w-4" />}
          Quiz
        </button>
      </div>
      {pending && <p className="text-center text-xs text-muted-foreground">Génération en cours, cela peut prendre une à deux minutes…</p>}

      <section>
        <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">Séances de révision</h3>
        {sessions.isLoading ? (
          <Loader2 className="mx-auto h-5 w-5 animate-spin text-muted-foreground" />
        ) : sessionList.length === 0 ? (
          <p className="rounded-2xl bg-background px-4 py-3 text-xs text-muted-foreground">
            {sessionsAvailable
              ? 'Aucune séance pour l’instant. « Réviser » crée des questions à partir des documents du cours.'
              : 'Les séances de révision guidées arrivent bientôt.'}
          </p>
        ) : (
          <ul className="space-y-2">
            {sessionList.map((session) => (
              <li key={session.id} className="flex items-center gap-2 rounded-2xl border border-border bg-card p-3">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium text-foreground">{session.title}</p>
                  <p className="text-xs text-muted-foreground">
                    {session.questionCount} questions · {formatDate(session.createdAt)}
                    {session.bestScorePercent !== null && ` · meilleur score ${session.bestScorePercent} %`}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => navigate(`/session/${session.id}`)}
                  className="flex items-center gap-1 rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-primary-foreground"
                >
                  <Play className="h-3 w-3" />
                  {session.inProgressAttemptId ? 'Reprendre' : session.attemptsCompleted > 0 ? 'Refaire' : 'Démarrer'}
                </button>
                <ConfirmDelete
                  title={session.title}
                  description="Les questions et les tentatives seront supprimées. Les XP déjà gagnés sont conservés."
                  onConfirm={() => removeSession.mutate(session.id, { onError: (e) => toast.error(errorMessage(e)) })}
                />
              </li>
            ))}
          </ul>
        )}
      </section>

      <section>
        <h3 className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">Quiz</h3>
        {quizzes.isLoading ? (
          <Loader2 className="mx-auto h-5 w-5 animate-spin text-muted-foreground" />
        ) : quizzes.error ? (
          <p className="rounded-2xl bg-background px-4 py-3 text-xs text-muted-foreground">{errorMessage(quizzes.error)}</p>
        ) : quizList.length === 0 ? (
          <p className="rounded-2xl bg-background px-4 py-3 text-xs text-muted-foreground">Aucun quiz pour l’instant.</p>
        ) : (
          <ul className="space-y-2">
            {quizList.map((quiz) => (
              <li key={quiz.id} className="flex items-center gap-2 rounded-2xl border border-border bg-card p-3">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium text-foreground">{quiz.title}</p>
                  <p className="text-xs text-muted-foreground">
                    {quiz.questionCount} questions · {formatDate(quiz.createdAt)}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => navigate(`/notebook/${notebookId}/quiz/${quiz.id}`)}
                  className="flex items-center gap-1 rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-primary-foreground"
                >
                  <Play className="h-3 w-3" /> Faire
                </button>
                <ConfirmDelete
                  title={quiz.title}
                  description="Le quiz et ses questions seront supprimés. Les XP déjà gagnés sont conservés."
                  onConfirm={() => removeQuiz.mutate(quiz, { onError: (e) => toast.error(errorMessage(e)) })}
                />
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
};

export default QuizList;
