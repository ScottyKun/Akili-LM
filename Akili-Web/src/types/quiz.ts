// Props des composants du module Quiz (quiz du Studio, voir hooks/api/useStudioQuizzes.ts).
import type { QuizCorrection, QuizOption as ApiQuizOption, QuizResult } from '@/lib/api/types';
import type { StudioQuizQuestion } from '@/hooks/api/useStudioQuizzes';

export type QuizOption = ApiQuizOption;

export interface QuizQuestionProps {
  question: StudioQuizQuestion;
  questionIndex: number;
  selectedAnswer: string | null;
  onAnswerSelect: (questionId: string, optionKey: string) => void;
  /** Indice affiché (le demander retire des XP à cette question). */
  hintVisible: boolean;
  onShowHint: () => void;
  /** Correction renvoyée par le backend ; absente pendant le quiz. */
  correction?: QuizCorrection;
}

export interface QuizOptionProps {
  option: QuizOption;
  isSelected: boolean;
  isCorrect: boolean;
  showResult: boolean;
  onSelect: () => void;
  disabled: boolean;
}

export interface QuizResultProps {
  result: QuizResult;
  onClose: () => void;
  onRetry: () => void;
}

export interface QuizHeaderProps {
  title: string;
  currentQuestion: number;
  totalQuestions: number;
  startTime: Date | null;
  onClose: () => void;
}
