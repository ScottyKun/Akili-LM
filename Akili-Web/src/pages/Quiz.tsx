import React, { useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { Loader2, Send } from 'lucide-react';
import { QuizHeader } from '@/components/quiz/QuizHeader';
import { QuizQuestion } from '@/components/quiz/QuizQuestion';
import { QuizResult } from '@/components/quiz/QuizResult';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { AppError, errorMessage } from '@/lib/error-message';
import { useStudioQuiz, useSubmitQuizResult } from '@/hooks/api/useStudioQuizzes';
import type { QuizResult as QuizResultData } from '@/lib/api/types';

/**
 * Quiz du Studio (généré par l'Edge Function generate-quiz) : réponses choisies librement,
 * puis correction et XP par le backend à la validation.
 */
const QuizPage: React.FC = () => {
  const { quizId, notebookId } = useParams();
  const navigate = useNavigate();
  const { data, isLoading, error, refetch } = useStudioQuiz(quizId);
  const submit = useSubmitQuizResult();

  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [hintsUsed, setHintsUsed] = useState<Set<string>>(new Set());
  const [result, setResult] = useState<QuizResultData | null>(null);
  const [showLeaveDialog, setShowLeaveDialog] = useState(false);
  const [round, setRound] = useState(0);
  // eslint-disable-next-line react-hooks/exhaustive-deps -- nouveau chrono à chaque essai
  const startTime = useMemo(() => new Date(), [round, data?.quiz.id]);

  const questions = data?.questions ?? [];
  const answeredCount = questions.filter((q) => answers[q.id] !== undefined).length;
  const allAnswered = questions.length > 0 && answeredCount === questions.length;

  const navigateBack = () => navigate(notebookId ? `/notebook/${notebookId}` : '/cours');
  const handleClose = () => (!result && answeredCount > 0 ? setShowLeaveDialog(true) : navigateBack());

  const handleSubmit = () => {
    if (!quizId) return;
    submit.mutate(
      {
        quizId,
        answers: Object.entries(answers).map(([questionId, optionId]) => ({ questionId, optionId })),
        hintsUsed: [...hintsUsed],
        durationSeconds: Math.round((Date.now() - startTime.getTime()) / 1000),
      },
      {
        onSuccess: (res) => {
          setResult(res);
          window.scrollTo({ top: 0, behavior: 'smooth' });
        },
        onError: (e) => toast.error(errorMessage(e)),
      },
    );
  };

  const handleRetry = () => {
    setResult(null);
    setAnswers({});
    setHintsUsed(new Set());
    setRound((r) => r + 1);
    window.scrollTo({ top: 0 });
  };

  if (isLoading) {
    return (
      <div className="min-h-screen bg-background px-4 py-10">
        <LoadingBlock label="Chargement du quiz…" />
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className="min-h-screen bg-background px-4 py-10">
        <div className="mx-auto max-w-md">
          <ErrorBlock error={error ?? new AppError('Ce quiz est introuvable.')} onRetry={() => refetch()} />
        </div>
      </div>
    );
  }

  if (questions.length === 0) {
    return (
      <div className="min-h-screen bg-background">
        <QuizHeader title={data.quiz.title} currentQuestion={0} totalQuestions={0} startTime={null} onClose={navigateBack} />
        <p className="mx-auto max-w-md px-4 py-10 text-center text-sm text-muted-foreground">
          Les questions de ce quiz ne sont pas encore prêtes. Reviens dans un instant.
        </p>
      </div>
    );
  }

  if (result) {
    const corrections = new Map(result.corrections.map((c) => [c.questionId, c]));
    return (
      <div className="min-h-screen bg-background">
        <QuizHeader title={data.quiz.title} currentQuestion={questions.length} totalQuestions={questions.length} startTime={null} onClose={navigateBack} />
        <div className="mx-auto max-w-2xl px-4 py-6">
          <QuizResult result={result} onClose={navigateBack} onRetry={handleRetry} />
          <h2 className="mb-3 mt-8 text-base font-semibold text-foreground">Correction</h2>
          {questions.map((question, index) => (
            <QuizQuestion
              key={question.id}
              question={question}
              questionIndex={index}
              selectedAnswer={answers[question.id] ?? null}
              onAnswerSelect={() => {}}
              hintVisible={false}
              onShowHint={() => {}}
              correction={corrections.get(question.id)}
            />
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-background">
      <QuizHeader
        title={data.quiz.title}
        currentQuestion={answeredCount}
        totalQuestions={questions.length}
        startTime={startTime}
        onClose={handleClose}
      />

      <div className="mx-auto max-w-2xl px-4 py-6">
        {questions.map((question, index) => (
          <QuizQuestion
            key={question.id}
            question={question}
            questionIndex={index}
            selectedAnswer={answers[question.id] ?? null}
            onAnswerSelect={(questionId, key) => setAnswers((prev) => ({ ...prev, [questionId]: key }))}
            hintVisible={hintsUsed.has(question.id)}
            onShowHint={() => setHintsUsed((prev) => new Set(prev).add(question.id))}
          />
        ))}

        <div className="sticky bottom-4 mt-6 flex justify-center">
          <button
            type="button"
            onClick={handleSubmit}
            disabled={!allAnswered || submit.isPending}
            className="flex items-center gap-2 rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground shadow-lg disabled:opacity-60"
          >
            {submit.isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
            {allAnswered ? 'Valider le quiz' : `Réponds à toutes les questions (${answeredCount}/${questions.length})`}
          </button>
        </div>
      </div>

      <AlertDialog open={showLeaveDialog} onOpenChange={setShowLeaveDialog}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Quitter le quiz ?</AlertDialogTitle>
            <AlertDialogDescription>
              Tu as répondu à {answeredCount} question(s) sur {questions.length}. Tes réponses ne seront pas enregistrées et ne
              rapporteront pas d’XP.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Continuer</AlertDialogCancel>
            <AlertDialogAction onClick={navigateBack} className="bg-destructive hover:bg-destructive/90">
              Quitter
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
};

export default QuizPage;
