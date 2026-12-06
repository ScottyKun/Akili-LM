import type { ReadingValue } from '@/lib/api/types';

/**
 * Réglages de lecture appliqués à l'affichage. Les mêmes pour tous les élèves : un élève accompagné a simplement
 * des valeurs pré-réglées. Aucun nom ici ne doit évoquer une adaptation (le code est lisible dans le navigateur).
 */
export interface ReadingSettings {
  fontFamily: 'system' | 'lexend' | 'andika' | 'opendyslexic';
  /** Taille du texte, en % de la taille normale. */
  fontScale: number;
  lineHeight: 'normal' | 'large' | 'very_large';
  letterSpacing: 'normal' | 'large' | 'very_large';
  wordByWord: boolean;
  /** Mots par minute. */
  wordByWordSpeed: number;
  lineHighlight: boolean;
  keyTermsHighlight: boolean;
  textToSpeech: boolean;
  oneBlockAtATime: boolean;
  numberColorCode: boolean;
  quizTimer: boolean;
}

export const defaultReadingSettings: ReadingSettings = {
  fontFamily: 'system',
  fontScale: 100,
  lineHeight: 'normal',
  letterSpacing: 'normal',
  wordByWord: false,
  wordByWordSpeed: 80,
  lineHighlight: false,
  keyTermsHighlight: false,
  textToSpeech: false,
  oneBlockAtATime: false,
  numberColorCode: false,
  quizTimer: true,
};

const bool = (v: ReadingValue | undefined, fallback: boolean) => (typeof v === 'boolean' ? v : fallback);
const num = (v: ReadingValue | undefined, fallback: number) => (typeof v === 'number' ? v : fallback);
const pick = <T extends string>(v: ReadingValue | undefined, allowed: readonly T[], fallback: T): T =>
  typeof v === 'string' && (allowed as readonly string[]).includes(v) ? (v as T) : fallback;

/** Valeurs renvoyées par le backend (clés snake_case) → réglages typés. */
export const toReadingSettings = (values: Record<string, ReadingValue> | undefined): ReadingSettings => {
  const d = defaultReadingSettings;
  if (!values) return d;
  return {
    fontFamily: pick(values.font_family, ['system', 'lexend', 'andika', 'opendyslexic'] as const, d.fontFamily),
    fontScale: num(values.font_scale, d.fontScale),
    lineHeight: pick(values.line_height, ['normal', 'large', 'very_large'] as const, d.lineHeight),
    letterSpacing: pick(values.letter_spacing, ['normal', 'large', 'very_large'] as const, d.letterSpacing),
    wordByWord: bool(values.word_by_word, d.wordByWord),
    wordByWordSpeed: num(values.word_by_word_speed, d.wordByWordSpeed),
    lineHighlight: bool(values.line_highlight, d.lineHighlight),
    keyTermsHighlight: bool(values.key_terms_highlight, d.keyTermsHighlight),
    textToSpeech: bool(values.text_to_speech, d.textToSpeech),
    oneBlockAtATime: bool(values.one_block_at_a_time, d.oneBlockAtATime),
    numberColorCode: bool(values.number_color_code, d.numberColorCode),
    quizTimer: bool(values.quiz_timer, d.quizTimer),
  };
};

export const fontStacks: Record<ReadingSettings['fontFamily'], string | null> = {
  system: null,
  lexend: "'Lexend', system-ui, sans-serif",
  andika: "'Andika', system-ui, sans-serif",
  opendyslexic: "'OpenDyslexic', system-ui, sans-serif",
};

export const lineHeights: Record<ReadingSettings['lineHeight'], number | null> = { normal: null, large: 1.8, very_large: 2.1 };

export const letterSpacings: Record<ReadingSettings['letterSpacing'], { letter: string; word: string } | null> = {
  normal: null,
  large: { letter: '0.04em', word: '0.12em' },
  very_large: { letter: '0.08em', word: '0.2em' },
};

/** Style d'un conteneur de lecture (utilisé quand les réglages ne s'appliquent pas à toute la page, ex. aperçu). */
export const readingStyle = (s: ReadingSettings): React.CSSProperties => ({
  fontFamily: fontStacks[s.fontFamily] ?? undefined,
  lineHeight: lineHeights[s.lineHeight] ?? undefined,
  letterSpacing: letterSpacings[s.letterSpacing]?.letter,
  wordSpacing: letterSpacings[s.letterSpacing]?.word,
});

/** Libellés lisibles des valeurs d'énumération (panneau de réglages, espace enseignant). */
export const valueLabels: Record<string, string> = {
  system: 'Police habituelle',
  lexend: 'Lexend',
  andika: 'Andika',
  opendyslexic: 'OpenDyslexic',
  normal: 'Normal',
  large: 'Large',
  very_large: 'Très large',
};
