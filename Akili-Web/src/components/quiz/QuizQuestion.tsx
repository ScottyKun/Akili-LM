import React from 'react';
import { Check, X } from 'lucide-react';
import { cn } from '@/lib/utils';
import RichText from '@/components/blocks/RichText';
import { QuizQuestionProps } from '@/types/quiz';
import { QuizOption } from './QuizOption';
import { QuizHint } from './QuizHint';

export const QuizQuestion: React.FC<QuizQuestionProps> = ({
  question,
  questionIndex,
  selectedAnswer,
  onAnswerSelect,
  hintVisible,
  onShowHint,
  correction,
}) => {
  const isSubmitted = !!correction;
  const isAnswerCorrect = correction?.correct ?? false;
  const isOptionCorrect = (key: string, text: string) =>
    !!correction && (correction.correctOptionId === key || (!correction.correctOptionId && correction.correctAnswer === text));

  return (
    <div className="mb-4 rounded-3xl border border-border bg-card p-5 shadow-sm">
      <div className="mb-4 flex items-start gap-3">
        <span
          className={cn(
            'flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-full text-sm font-semibold',
            !isSubmitted && 'bg-secondary text-foreground',
            isSubmitted && isAnswerCorrect && 'bg-[#1E8A5A] text-white',
            isSubmitted && !isAnswerCorrect && 'bg-destructive text-white',
          )}
        >
          {isSubmitted ? isAnswerCorrect ? <Check className="h-4 w-4" /> : <X className="h-4 w-4" /> : questionIndex + 1}
        </span>
        <p className="flex-1 whitespace-pre-line text-base leading-relaxed text-foreground"><RichText text={question.prompt} /></p>
      </div>

      <div className="space-y-2.5 sm:ml-11">
        {question.options.map((option) => (
          <QuizOption
            key={option.key}
            option={option}
            isSelected={(isSubmitted ? correction?.yourOptionId : selectedAnswer) === option.key}
            isCorrect={isOptionCorrect(option.key, option.text)}
            showResult={isSubmitted}
            onSelect={() => onAnswerSelect(question.id, option.key)}
            disabled={isSubmitted}
          />
        ))}
      </div>

      {!isSubmitted && question.hint && (
        <div className="sm:ml-11">
          <QuizHint hint={question.hint} isVisible={hintVisible} onShow={onShowHint} />
        </div>
      )}

      {isSubmitted && correction?.explanation && (
        <div className="mt-4 rounded-2xl bg-secondary p-3.5 sm:ml-11">
          <p className="mb-1 text-xs font-semibold text-muted-foreground">Explication</p>
          <div className="space-y-1 text-sm text-foreground">
            {correction.explanation.split('\n').filter((line) => line.trim()).map((line, i) => (
              <p key={i}><RichText text={line} /></p>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export default QuizQuestion;
