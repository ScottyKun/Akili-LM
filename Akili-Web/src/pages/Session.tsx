import { useEffect, useMemo, useRef, useState } from 'react';
import { Navigate, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Lightbulb, Loader2, MessageCircle, Mic, PartyPopper, RotateCcw } from 'lucide-react';
import { toast } from 'sonner';
import AppShell from '@/components/layout/AppShell';
import AkiliOrb from '@/components/session/AkiliOrb';
import { akiliPhases, type AkiliPhase } from '@/components/session/akili-phases';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { errorMessage } from '@/lib/error-message';
import { useAuth } from '@/contexts/AuthContext';
import { getFirstName } from '@/lib/display-name';
import { useProfile } from '@/hooks/api/useProfile';
import { useAttemptActions, useStartAttempt } from '@/hooks/api/useAttempt';
import type { AnswerResult, AttemptQuestion, AttemptResult } from '@/lib/api/types';
import { cn } from '@/lib/utils';

type Phase = Exclude<AkiliPhase, 'thinking'>;

const phases = akiliPhases;

const firstOpenIndex = (questions: AttemptQuestion[]) => {
  const index = questions.findIndex((q) => !q.state?.locked);
  return index === -1 ? questions.length - 1 : index;
};

/** Séance de révision : une question à la fois, corrigée par le backend, XP à la fin. */
const Session = () => {
  const { sessionId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { data: profile } = useProfile();
  const { data: attempt, isLoading, error, refetch } = useStartAttempt(sessionId);
  const actions = useAttemptActions(attempt?.id);
  const inputRef = useRef<HTMLInputElement>(null);

  const firstName = getFirstName(profile, user);
  const questions = useMemo(() => attempt?.questions ?? [], [attempt]);

  const [index, setIndex] = useState(0);
  const [phase, setPhase] = useState<Phase>('listening');
  const [answer, setAnswer] = useState('');
  const [hint, setHint] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<AnswerResult | null>(null);
  const [result, setResult] = useState<AttemptResult | null>(null);

  useEffect(() => {
    if (attempt) setIndex(firstOpenIndex(attempt.questions));
  }, [attempt]);

  if (!sessionId) return <Navigate to="/cours" replace />;
  if (isLoading) return <AppShell><LoadingBlock label="AKILI ouvre ta séance…" /></AppShell>;
  if (error || !attempt) return <AppShell><ErrorBlock error={error} onRetry={() => refetch()} /></AppShell>;

  const question = questions[index];
  const subject = attempt.session.subject;
  const current = phases[phase];
  const busy = actions.answer.isPending || actions.reveal.isPending || actions.complete.isPending;
  const isLast = index + 1 >= questions.length;

  const bubble = (() => {
    if (hint && phase === 'listening') return hint;
    if (phase === 'correct') return firstName ? `Bravo ${firstName}, c’est ça !` : 'Bravo, c’est ça !';
    if (phase === 'retry') {
      const left = feedback?.remainingTries ?? 0;
      return `Presque ! Il te reste ${left} essai${left > 1 ? 's' : ''}.`;
    }
    if (phase === 'reveal') return 'Pas grave, on retient la réponse pour la prochaine fois.';
    return 'Je t’écoute, prends ton temps…';
  })();

  const submit = (value: string) => {
    if (!value.trim() || busy) return;
    actions.answer.mutate(
      { questionId: question.id, answer: value },
      {
        onSuccess: (res) => {
          setFeedback(res);
          setPhase(res.correct ? 'correct' : res.locked ? 'reveal' : 'retry');
        },
        onError: (e) => toast.error(errorMessage(e)),
      },
    );
  };

  const skip = () => {
    if (busy) return;
    actions.reveal.mutate(question.id, {
      onSuccess: (res) => {
        setFeedback(res);
        setPhase('reveal');
      },
      onError: (e) => toast.error(errorMessage(e)),
    });
  };

  const askHint = () => {
    if (hint || !question.hasHint) return;
    actions.hint.mutate(question.id, {
      onSuccess: (res) => setHint(res.hint),
      onError: (e) => toast.error(errorMessage(e)),
    });
  };

  const retry = () => {
    setPhase('listening');
    setAnswer('');
    setTimeout(() => inputRef.current?.focus(), 0);
  };

  const goNext = () => {
    if (isLast) {
      actions.complete.mutate(undefined, {
        onSuccess: setResult,
        onError: (e) => toast.error(errorMessage(e)),
      });
      return;
    }
    setIndex(index + 1);
    setPhase('listening');
    setAnswer('');
    setHint(null);
    setFeedback(null);
  };

  if (result) {
    return (
      <AppShell title="AKILI">
        <div className="rounded-3xl bg-gradient-to-b from-card to-secondary px-4 pb-6 pt-6">
          <div className="flex flex-col items-center gap-3 text-center">
            <AkiliOrb glow="#1E8A5A" className="h-32 w-32" />
            <h1 className="text-lg font-semibold text-foreground">Séance terminée !</h1>
            <p className="text-sm text-muted-foreground">
              {result.correctCount} / {result.questionCount} bonnes réponses
            </p>
          </div>

          {result.levelUp && (
            <div className="mt-5 flex items-center gap-3 rounded-2xl bg-primary px-4 py-3 text-primary-foreground">
              <PartyPopper className="h-5 w-5" />
              <p className="text-sm font-semibold">
                Niveau {result.levelUp.newLevel} atteint : {result.levelUp.title} !
              </p>
            </div>
          )}

          <div className="mt-5 rounded-2xl bg-card p-4 shadow-sm">
            <p className="mb-3 text-center text-2xl font-bold text-foreground">+{result.xp.total} XP</p>
            {result.xp.message && <p className="mb-3 text-center text-xs text-muted-foreground">{result.xp.message}</p>}
            <ul className="space-y-1.5">
              {result.xp.breakdown.map((line) => (
                <li key={line.reason} className="flex justify-between text-sm">
                  <span className="text-muted-foreground">{line.label}</span>
                  <span className="font-medium text-foreground">+{line.amount}</span>
                </li>
              ))}
            </ul>
            {result.progress.nextLevel && (
              <p className="mt-3 text-center text-xs text-muted-foreground">
                Encore {result.progress.xpToNextLevel} XP avant « {result.progress.nextLevel.title} »
              </p>
            )}
          </div>

          <div className="mt-5 space-y-2">
            {result.corrections.map((c) => (
              <div key={c.questionId} className="rounded-2xl bg-card px-4 py-3 text-sm shadow-sm">
                <p className="font-medium text-foreground">{c.prompt}</p>
                <p className={cn('mt-1', c.correct ? 'text-emerald-700' : 'text-orange-700')}>
                  {c.correct ? '✓ ' : '→ '}
                  {c.correctAnswer}
                </p>
              </div>
            ))}
          </div>

          <div className="mt-6 grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => navigate(subject ? `/cours/${subject.code}` : '/cours')}
              className="rounded-full bg-card px-4 py-3 text-sm font-semibold text-foreground shadow-sm"
            >
              Mes cours
            </button>
            <button
              type="button"
              onClick={() => navigate('/progres')}
              className="rounded-full bg-primary px-4 py-3 text-sm font-semibold text-primary-foreground"
            >
              Ma progression
            </button>
          </div>
        </div>
      </AppShell>
    );
  }

  const primary =
    phase === 'listening'
      ? { label: 'Valider ma réponse', icon: ArrowRight, onClick: () => submit(answer), disabled: !answer.trim() || busy }
      : phase === 'retry'
        ? { label: 'Réessayer', icon: RotateCcw, onClick: retry, disabled: false }
        : { label: isLast ? 'Terminer la séance' : 'Question suivante', icon: ArrowRight, onClick: goNext, disabled: busy };
  const PrimaryIcon = busy ? Loader2 : primary.icon;
  const hasOptions = question.type !== 'SHORT_ANSWER';

  return (
    <AppShell title="AKILI">
      <div className={cn('rounded-3xl bg-gradient-to-b px-4 pb-5 pt-4 transition-colors duration-500', current.background)}>
        <div className="mb-4 flex items-center gap-3">
          <button
            type="button"
            onClick={() => navigate(-1)}
            aria-label="Retour"
            className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
          <h1 className="text-lg font-semibold text-foreground">Séance de révision</h1>
        </div>

        <div className="mb-4 flex items-center gap-3 rounded-2xl bg-card px-4 py-3 shadow-sm">
          {subject && <SubjectBadge subject={subject} />}
          <div className="min-w-0 flex-1">
            <p className="text-sm font-semibold text-foreground">{subject?.label ?? 'Révision'}</p>
            <p className="truncate text-xs text-muted-foreground">{attempt.session.title}</p>
          </div>
        </div>

        <div className="mb-3 flex items-center justify-between">
          <span className="inline-flex items-center gap-2 rounded-full bg-card px-3 py-1 text-xs font-medium text-foreground shadow-sm">
            <span className="h-2 w-2 rounded-full" style={{ backgroundColor: current.color }} />
            {current.label}
          </span>
          <span className="text-xs text-muted-foreground">
            Question {index + 1} / {questions.length}
          </span>
        </div>

        <div className="mb-2 flex items-start gap-2">
          <AkiliOrb glow={current.color} className="h-9 w-9 shrink-0" />
          <p className="rounded-2xl rounded-tl-sm bg-card px-4 py-2 text-sm text-foreground shadow-sm">{bubble}</p>
        </div>

        <div className="flex justify-center py-4">
          <AkiliOrb glow={current.color} className="h-40 w-40 md:h-52 md:w-52" />
        </div>

        <div className="rounded-2xl bg-card p-4 shadow-sm">
          <div className="mb-3 flex items-start gap-3">
            <button
              type="button"
              onClick={() => toast('La réponse à voix haute arrive plus tard')}
              aria-label="Répondre à voix haute"
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-white"
              style={{ backgroundColor: current.color }}
            >
              <Mic className="h-4 w-4" />
            </button>
            <p className="whitespace-pre-line pt-1.5 text-sm font-semibold text-foreground">{question.prompt}</p>
          </div>

          {(phase === 'correct' || phase === 'reveal') && feedback && (
            <div className="mb-3 rounded-xl bg-secondary px-4 py-3 text-sm">
              <p className="font-semibold text-foreground">{feedback.correctAnswer}</p>
              {feedback.explanation && <p className="mt-1 text-muted-foreground">{feedback.explanation}</p>}
            </div>
          )}

          {phase === 'listening' && hasOptions && (
            <div className="mb-3 grid gap-2">
              {question.options.map((option) => (
                <button
                  key={option.key}
                  type="button"
                  disabled={busy}
                  onClick={() => submit(option.key)}
                  className="rounded-xl border border-border bg-background px-4 py-2.5 text-left text-sm text-foreground hover:bg-secondary disabled:opacity-50"
                >
                  {option.text}
                </button>
              ))}
            </div>
          )}

          {phase === 'listening' && !hasOptions && (
            <input
              ref={inputRef}
              value={answer}
              onChange={(e) => setAnswer(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && submit(answer)}
              placeholder="Écris ta réponse…"
              autoFocus
              className="mb-3 w-full rounded-xl border border-border bg-background px-4 py-2.5 text-sm outline-none focus:ring-2 focus:ring-ring"
            />
          )}

          {!(phase === 'listening' && hasOptions) && (
            <button
              type="button"
              onClick={primary.onClick}
              disabled={primary.disabled}
              className="flex w-full items-center justify-center gap-2 rounded-full px-4 py-3 text-sm font-semibold text-white transition-opacity disabled:opacity-50"
              style={{ backgroundColor: current.color }}
            >
              <PrimaryIcon className={cn('h-4 w-4', busy && 'animate-spin')} />
              {primary.label}
            </button>
          )}
        </div>

        {(phase === 'listening' || phase === 'retry') && (
          <div className="mt-4 grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={askHint}
              disabled={!question.hasHint || !!hint}
              className="flex items-center justify-center gap-1.5 whitespace-nowrap rounded-full bg-card px-2 py-2.5 text-xs font-medium text-foreground shadow-sm disabled:opacity-50"
            >
              <Lightbulb className="h-4 w-4" style={{ color: current.color }} /> Indice
            </button>
            <button
              type="button"
              onClick={() => (phase === 'listening' ? inputRef.current?.focus() : retry())}
              className="flex items-center justify-center gap-1.5 whitespace-nowrap rounded-full bg-card px-2 py-2.5 text-xs font-medium text-foreground shadow-sm"
            >
              <MessageCircle className="h-4 w-4" style={{ color: current.color }} /> Je réponds
            </button>
            <button
              type="button"
              onClick={skip}
              disabled={busy}
              className="flex items-center justify-center gap-1.5 whitespace-nowrap rounded-full bg-card px-2 py-2.5 text-xs font-medium text-foreground shadow-sm disabled:opacity-50"
            >
              <ArrowRight className="h-4 w-4" style={{ color: current.color }} /> Passer
            </button>
          </div>
        )}
      </div>
    </AppShell>
  );
};

export default Session;
