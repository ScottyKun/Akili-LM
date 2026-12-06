import React from 'react';
import { Check, X } from 'lucide-react';
import { cn } from '@/lib/utils';
import RichText from '@/components/blocks/RichText';
import { QuizOptionProps } from '@/types/quiz';

export const QuizOption: React.FC<QuizOptionProps> = ({ option, isSelected, isCorrect, showResult, onSelect, disabled }) => {
  const state = !showResult ? (isSelected ? 'selected' : 'idle') : isCorrect ? 'correct' : isSelected ? 'wrong' : 'idle';

  return (
    <button
      type="button"
      onClick={onSelect}
      disabled={disabled}
      aria-pressed={isSelected}
      className={cn(
        'flex w-full items-center gap-3 rounded-2xl border-2 p-3.5 text-left transition-colors',
        state === 'idle' && 'border-border bg-card',
        state === 'idle' && !disabled && 'hover:bg-secondary',
        state === 'selected' && 'border-primary bg-primary/5',
        state === 'correct' && 'border-[#1E8A5A] bg-[#EEF8F1]',
        state === 'wrong' && 'border-destructive bg-destructive/5',
      )}
    >
      <span
        className={cn(
          'flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-full border-2 text-sm font-semibold',
          state === 'idle' && 'border-border text-muted-foreground',
          state === 'selected' && 'border-primary bg-primary text-primary-foreground',
          state === 'correct' && 'border-[#1E8A5A] bg-[#1E8A5A] text-white',
          state === 'wrong' && 'border-destructive bg-destructive text-white',
        )}
      >
        {state === 'correct' ? <Check className="h-4 w-4" /> : state === 'wrong' ? <X className="h-4 w-4" /> : option.key.toUpperCase().slice(0, 1)}
      </span>
      {/* Texte brut : le contenu est généré par un modèle, jamais interprété comme du HTML. */}
      <span className={cn('flex-1 whitespace-pre-line text-sm text-foreground', state === 'correct' && 'font-medium')}><RichText text={option.text} /></span>
    </button>
  );
};

export default QuizOption;
