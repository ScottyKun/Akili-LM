import React from 'react';
import { Lightbulb } from 'lucide-react';
import RichText from '@/components/blocks/RichText';

interface QuizHintProps {
  hint: string;
  isVisible: boolean;
  onShow: () => void;
}

/** Indice : une fois affiché il reste visible (et compte comme utilisé pour les XP). */
export const QuizHint: React.FC<QuizHintProps> = ({ hint, isVisible, onShow }) => (
  <div className="mt-4">
    {isVisible ? (
      <div className="flex items-start gap-2 rounded-2xl border border-brand/30 bg-brand/10 p-3.5">
        <Lightbulb className="mt-0.5 h-4 w-4 flex-shrink-0 text-brand" />
        <p className="text-sm text-foreground"><RichText text={hint} /></p>
      </div>
    ) : (
      <button
        type="button"
        onClick={onShow}
        className="inline-flex items-center gap-2 rounded-full border border-border bg-card px-3.5 py-1.5 text-xs font-medium text-foreground hover:bg-secondary"
      >
        <Lightbulb className="h-3.5 w-3.5" /> Voir l’indice (moins d’XP)
      </button>
    )}
  </div>
);

export default QuizHint;
