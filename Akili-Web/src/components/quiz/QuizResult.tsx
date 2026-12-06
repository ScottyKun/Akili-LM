import React from 'react';
import { ArrowLeft, Clock, PartyPopper, RefreshCw } from 'lucide-react';
import { QuizResultProps } from '@/types/quiz';

const formatTime = (seconds: number) => `${Math.floor(seconds / 60)} min ${seconds % 60} s`;

const encouragement = (percent: number) =>
  percent >= 90 ? 'Excellent !' : percent >= 70 ? 'Très bien !' : percent >= 50 ? 'Pas mal, continue !' : 'Continue à t’entraîner, ça va venir.';

export const QuizResult: React.FC<QuizResultProps> = ({ result, onClose, onRetry }) => (
  <div className="rounded-3xl border border-border bg-card p-6 shadow-sm">
    <p className="text-center text-sm text-muted-foreground">{result.quizTitle}</p>
    <p className="mt-3 text-center text-5xl font-bold text-foreground">
      {result.correctCount}/{result.questionCount}
    </p>
    <p className="mt-1 text-center text-sm text-muted-foreground">
      {result.scorePercent} % · {encouragement(result.scorePercent)}
    </p>

    {result.levelUp && (
      <p className="mt-4 flex items-center justify-center gap-2 rounded-2xl bg-brand/10 px-4 py-2.5 text-sm font-semibold text-brand">
        <PartyPopper className="h-4 w-4" /> Niveau {result.levelUp.newLevel} atteint : {result.levelUp.title} !
      </p>
    )}

    <div className="mt-5 rounded-2xl bg-background p-4">
      <p className="mb-2 text-center text-2xl font-bold text-foreground">+{result.xp.total} XP</p>
      {result.xp.message && <p className="mb-2 text-center text-xs text-muted-foreground">{result.xp.message}</p>}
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

    <p className="mt-4 flex items-center justify-center gap-1.5 text-xs text-muted-foreground">
      <Clock className="h-3.5 w-3.5" /> {formatTime(result.durationSeconds)}
    </p>

    <div className="mt-5 grid grid-cols-2 gap-2">
      <button type="button" onClick={onClose} className="flex items-center justify-center gap-2 rounded-full bg-secondary px-4 py-2.5 text-sm font-semibold text-foreground">
        <ArrowLeft className="h-4 w-4" /> Retour au cours
      </button>
      <button type="button" onClick={onRetry} className="flex items-center justify-center gap-2 rounded-full bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground">
        <RefreshCw className="h-4 w-4" /> Refaire
      </button>
    </div>
  </div>
);

export default QuizResult;
