/**
 * États visuels d'AKILI, partagés par la séance de révision et la discussion : couleur des jointures de l'orbe,
 * pastille d'état et dégradé de fond. Une seule source pour garder les deux écrans cohérents.
 */
export type AkiliPhase = 'listening' | 'thinking' | 'correct' | 'retry' | 'reveal';

export const akiliPhases: Record<AkiliPhase, { label: string; color: string; background: string }> = {
  listening: { label: 'AKILI t’écoute', color: '#2F7BE5', background: 'from-[#EEF5FE] to-[#D9E8FB]' },
  thinking: { label: 'AKILI réfléchit…', color: '#B08A4E', background: 'from-[#FBF5EC] to-[#F1E4CF]' },
  correct: { label: 'Bonne réponse', color: '#1E8A5A', background: 'from-[#EEF8F1] to-[#D5EEDF]' },
  retry: { label: 'On corrige ensemble', color: '#E8701F', background: 'from-[#FEF4EA] to-[#FBE2CC]' },
  reveal: { label: 'La réponse', color: '#6B5FBF', background: 'from-[#F3F1FC] to-[#E2DEF7]' },
};
