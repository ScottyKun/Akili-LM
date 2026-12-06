import { Fragment, useMemo, type ReactNode } from 'react';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';
import { splitNumbers, type DigitRole } from '@/lib/number-colors';
import MathText from './MathText';
import { repairLatex } from '@/lib/latex';

const digitColor: Record<DigitRole, string> = {
  hundreds: 'var(--num-hundreds)',
  tens: 'var(--num-tens)',
  units: 'var(--num-units)',
  comma: 'var(--num-comma)',
  decimal: 'var(--num-decimal)',
};

const escape = (value: string) => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/** Nombres colorés par rang, si le réglage est actif. */
const Numbers = ({ text, colored }: { text: string; colored: boolean }) => {
  if (!colored) return <>{text}</>;
  return (
    <>
      {splitNumbers(text).map((piece, i) =>
        piece.kind === 'text' ? (
          <Fragment key={i}>{piece.text}</Fragment>
        ) : (
          <span key={i} className="whitespace-nowrap font-semibold">
            {piece.digits.map((d, j) => (
              <span
                key={j}
                style={{
                  color: d.role ? (d.thousands && d.role === 'tens' ? 'var(--num-thousands-tens)' : digitColor[d.role]) : undefined,
                  backgroundColor: d.thousands ? 'var(--num-thousands-bg)' : undefined,
                }}
              >
                {d.char}
              </span>
            ))}
          </span>
        ),
      )}
    </>
  );
};

// Formules : $$…$$, $…$ ou \(…\). Avec le code couleur, une fraction écrite « 3/4 » est aussi affichée en fraction.
const MATH = /(\$\$[^$]+\$\$|\$[^$\n]+\$|\\\(.+?\\\))/g;
const PLAIN_FRACTION = /(?<![\d/,])(\d{1,3})\s?\/\s?(\d{1,3})(?![\d/,])/g;

const mathOf = (part: string) =>
  part.startsWith('$$') ? part.slice(2, -2) : part.startsWith('$') ? part.slice(1, -1) : part.slice(2, -2);

/**
 * Texte d'un bloc : formules rendues, mots importants surlignés et chiffres colorés selon les réglages de lecture.
 */
const RichText = ({ text, keyTerms = [] }: { text: string; keyTerms?: string[] }) => {
  const { keyTermsHighlight, numberColorCode } = useReadingSettings();

  const termPattern = useMemo(() => {
    const terms = keyTerms.map((t) => t.trim()).filter((t) => t.length > 1).sort((a, b) => b.length - a.length);
    if (!keyTermsHighlight || terms.length === 0) return null;
    return new RegExp(`(?<![\\p{L}\\p{N}])(${terms.map(escape).join('|')})(?![\\p{L}\\p{N}])`, 'giu');
  }, [keyTerms, keyTermsHighlight]);

  const textPart = (part: string, key: number) =>
    !termPattern ? (
      <Numbers key={key} text={part} colored={numberColorCode} />
    ) : (
      <Fragment key={key}>
        {part.split(termPattern).map((chunk, j) =>
          j % 2 === 1 ? (
            <mark key={j} className="rounded bg-yellow-200/80 px-0.5 text-inherit dark:bg-yellow-500/30">
              <Numbers text={chunk} colored={numberColorCode} />
            </mark>
          ) : (
            <Numbers key={j} text={chunk} colored={numberColorCode} />
          ),
        )}
      </Fragment>
    );

  /** Hors formule : avec le code couleur, une fraction écrite « 3/4 » est affichée comme une vraie fraction. */
  const plainPart = (part: string, key: number) => {
    if (!numberColorCode) return textPart(part, key);
    const pieces: ReactNode[] = [];
    let last = 0;
    for (const m of part.matchAll(PLAIN_FRACTION)) {
      const start = m.index ?? 0;
      if (start > last) pieces.push(textPart(part.slice(last, start), pieces.length));
      pieces.push(<MathText key={pieces.length} tex={`\\frac{${m[1]}}{${m[2]}}`} />);
      last = start + m[0].length;
    }
    if (last < part.length) pieces.push(textPart(part.slice(last), pieces.length));
    return <Fragment key={key}>{pieces}</Fragment>;
  };

  return (
    <>
      {repairLatex(text).split(MATH).map((part, i) => (i % 2 === 1 ? <MathText key={i} tex={mathOf(part)} /> : plainPart(part, i)))}
    </>
  );
};

export default RichText;
