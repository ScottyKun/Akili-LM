import React, { useEffect, useState } from 'react';
import { ArrowLeft, Clock } from 'lucide-react';
import { QuizHeaderProps } from '@/types/quiz';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';

const formatTime = (seconds: number) =>
  `${Math.floor(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}`;

export const QuizHeader: React.FC<QuizHeaderProps> = ({ title, currentQuestion, totalQuestions, startTime, onClose }) => {
  const [elapsed, setElapsed] = useState(0);
  // Réglage de lecture : pas de chrono visible pour les élèves que le temps met sous pression.
  const { quizTimer } = useReadingSettings();

  useEffect(() => {
    if (!startTime) return;
    const interval = setInterval(() => setElapsed(Math.floor((Date.now() - startTime.getTime()) / 1000)), 1000);
    return () => clearInterval(interval);
  }, [startTime]);

  const percent = totalQuestions > 0 ? (currentQuestion / totalQuestions) * 100 : 0;

  return (
    <header className="sticky top-0 z-10 border-b border-border bg-card/95 backdrop-blur">
      <div className="mx-auto max-w-2xl px-4 py-3">
        <div className="mb-2.5 flex items-center gap-3">
          <button
            type="button"
            onClick={onClose}
            aria-label="Retour au cours"
            className="flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-full bg-background"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
          <h1 className="flex-1 truncate text-base font-semibold text-foreground">{title}</h1>
          {quizTimer && (
            <span className="flex items-center gap-1.5 text-sm text-muted-foreground">
              <Clock className="h-4 w-4" />
              <span className="font-mono">{formatTime(elapsed)}</span>
            </span>
          )}
        </div>
        <div className="flex items-center gap-3">
          <div className="h-2 flex-1 overflow-hidden rounded-full bg-secondary">
            <div className="h-full rounded-full bg-primary transition-all duration-300" style={{ width: `${percent}%` }} />
          </div>
          <span className="whitespace-nowrap text-xs font-medium text-muted-foreground">
            {currentQuestion} / {totalQuestions}
          </span>
        </div>
      </div>
    </header>
  );
};

export default QuizHeader;
