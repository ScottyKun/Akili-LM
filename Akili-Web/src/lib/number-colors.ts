/**
 * Découpe un texte en morceaux pour colorer les chiffres selon leur rang (centaines bleu, dizaines orange,
 * unités vert, classe des mille sur fond orange, virgule rouge, partie décimale violette).
 * Règle des fiches de référence : seuls les nombres de 2 chiffres ou plus, ou décimaux, sont colorés.
 * Le LaTeX ($…$) n'est jamais touché.
 */
export type DigitRole = 'hundreds' | 'tens' | 'units' | 'comma' | 'decimal';

export type TextPiece =
  | { kind: 'text'; text: string }
  | { kind: 'number'; digits: { char: string; role: DigitRole | null; thousands: boolean }[] };

// Entier avec séparateurs de milliers (espace, espace fine insécable) ou non, partie décimale facultative.
const NUMBER = /\d{1,3}(?:[ \u202F\u00A0]\d{3})+(?:,\d+)?|\d+(?:,\d+)?/g;

const rankRole = (rank: number): DigitRole => (['units', 'tens', 'hundreds'] as const)[rank % 3];

export const splitNumber = (raw: string): TextPiece => {
  const [integerPart, decimalPart] = raw.split(',');
  const integerDigits = integerPart.replace(/\D/g, '');
  if (decimalPart === undefined && integerDigits.length < 2) return { kind: 'text', text: raw };

  const digits: { char: string; role: DigitRole | null; thousands: boolean }[] = [];
  let rank = integerDigits.length - 1;
  for (const char of integerPart) {
    if (/\d/.test(char)) {
      digits.push({ char, role: rankRole(rank), thousands: rank >= 3 && rank <= 5 });
      rank -= 1;
    } else {
      digits.push({ char, role: null, thousands: false });
    }
  }
  if (decimalPart !== undefined) {
    digits.push({ char: ',', role: 'comma', thousands: false });
    for (const char of decimalPart) digits.push({ char, role: 'decimal', thousands: false });
  }
  return { kind: 'number', digits };
};

export const splitNumbers = (text: string): TextPiece[] => {
  const pieces: TextPiece[] = [];
  let last = 0;
  for (const match of text.matchAll(NUMBER)) {
    const start = match.index ?? 0;
    // Ne pas couper un mot qui contient des chiffres (ex. « 3e », « H2O ») : on laisse tel quel.
    const before = text[start - 1];
    const after = text[start + match[0].length];
    if ((before && /[A-Za-zÀ-ÿ]/.test(before)) || (after && /[A-Za-zÀ-ÿ]/.test(after))) continue;
    if (start > last) pieces.push({ kind: 'text', text: text.slice(last, start) });
    pieces.push(splitNumber(match[0]));
    last = start + match[0].length;
  }
  if (last < text.length) pieces.push({ kind: 'text', text: text.slice(last) });
  return pieces;
};
