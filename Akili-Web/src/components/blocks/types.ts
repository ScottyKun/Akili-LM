/**
 * Contrat des contenus générés par l'IA (fiches, résumé, chat, séances) : des blocs typés, jamais de HTML ni de
 * couleurs. Le frontend choisit le rendu de chaque bloc et applique les réglages de lecture de l'élève.
 * Les champs suivent le JSON produit par les workflows n8n (snake_case conservé : key_terms, to_remember).
 */
export type GrammarRole = 'subject' | 'verb' | 'complement' | 'adjective' | 'determiner' | 'radical' | 'ending' | 'time_marker';

export type ContentBlock =
  | { type: 'paragraph'; text: string }
  | { type: 'definition'; term: string; text: string }
  | { type: 'steps'; items: string[]; title?: string }
  | { type: 'example'; text: string }
  | { type: 'reminder'; text: string }
  | { type: 'tip'; text: string }
  | { type: 'table'; columns: string[]; rows: string[][]; title?: string }
  | { type: 'annotated'; segments: { text: string; role?: GrammarRole | null }[] };

/** Rubriques d'une carte mentale (vocabulaire fixe : l'élève sait où trouver chaque information). */
export const RUBRICS = [
  'DÉFINITION', 'TYPES', 'FORMULES', 'RÈGLE', 'VOCABULAIRE', 'TABLEAU', 'CALCUL', 'CONVERTIR',
  'TRANSFORMATION', 'ZOOM SUR', 'TERMINAISONS', 'FORMATION', 'EN PRATIQUE', 'À QUOI ÇA SERT ?',
] as const;
export type Rubric = (typeof RUBRICS)[number];

/** Icônes du centre de la carte (catalogue fixe : le modèle choisit un nom, le frontend dessine). */
export const ANCHOR_ICONS = [
  'clock', 'scale', 'pool', 'train', 'ruler', 'pizza', 'book', 'pencil', 'globe', 'leaf', 'lightbulb',
  'magnifier', 'puzzle', 'rocket', 'map', 'flask', 'music', 'heart',
] as const;
export type AnchorIcon = (typeof ANCHOR_ICONS)[number];

export interface Branch {
  rubric: Rubric;
  blocks: ContentBlock[];
}

/** Fiche de révision en carte mentale (sortie du workflow « AkiliLM - Fiches de revision »). */
export interface MindCard {
  title: string;
  anchor: { icon: AnchorIcon; object?: string; phrase?: string };
  branches: Branch[];
  worked_example?: { statement: string; steps: string[]; answer: string };
  alerts: string[];
  to_remember: string[];
  key_terms: string[];
}

/** Texte brut d'un bloc (lecture mot à mot, lecture à voix haute). */
export const blockText = (block: ContentBlock): string => {
  switch (block.type) {
    case 'definition':
      return `${block.term} : ${block.text}`;
    case 'steps':
      return [block.title, ...block.items.map((item, i) => `Étape ${i + 1}. ${item}`)].filter(Boolean).join(' ');
    case 'table':
      return [block.title, block.columns.join(', '), ...block.rows.map((r) => r.join(', '))].filter(Boolean).join('. ');
    case 'annotated':
      return block.segments.map((s) => s.text).join('');
    default:
      return block.text;
  }
};

export const grammarLabels: Record<GrammarRole, { label: string; mark?: string }> = {
  subject: { label: 'Sujet', mark: 'S' },
  verb: { label: 'Verbe', mark: 'V' },
  complement: { label: 'Complément' },
  adjective: { label: 'Adjectif' },
  determiner: { label: 'Déterminant' },
  radical: { label: 'Radical' },
  ending: { label: 'Terminaison' },
  time_marker: { label: 'Indicateur de temps' },
};

/** Couleur d'une fonction grammaticale (variables CSS de index.css). */
export const roleColor = (role: GrammarRole) => `var(--gram-${role === 'time_marker' ? 'time' : role})`;

const BLOCK_TYPES = new Set(['paragraph', 'definition', 'steps', 'example', 'reminder', 'tip', 'table', 'annotated']);

/** Garde les blocs bien formés (le contenu vient d'un modèle : on ne lui fait pas confiance aveuglément). */
export const sanitizeBlocks = (value: unknown): ContentBlock[] =>
  (Array.isArray(value) ? value : []).filter((b): b is ContentBlock => {
    if (!b || typeof b !== 'object' || !BLOCK_TYPES.has((b as { type?: string }).type ?? '')) return false;
    const block = b as Record<string, unknown>;
    switch (block.type) {
      case 'steps':
        return Array.isArray(block.items) && block.items.every((i) => typeof i === 'string');
      case 'definition':
        return typeof block.term === 'string' && typeof block.text === 'string';
      case 'table':
        return Array.isArray(block.columns) && Array.isArray(block.rows);
      case 'annotated':
        return Array.isArray(block.segments);
      default:
        return typeof block.text === 'string';
    }
  });

/** Résumé du cours en blocs (colonne notebooks.summary_blocks : { blocks, key_terms } ou tableau). */
export const parseSummaryBlocks = (value: unknown): { blocks: ContentBlock[]; keyTerms: string[] } | null => {
  if (!value) return null;
  const raw = Array.isArray(value) ? { blocks: value, key_terms: [] } : (value as { blocks?: unknown; key_terms?: unknown });
  const blocks = sanitizeBlocks(raw.blocks);
  if (blocks.length === 0) return null;
  const keyTerms = Array.isArray(raw.key_terms) ? raw.key_terms.filter((t): t is string => typeof t === 'string') : [];
  return { blocks, keyTerms };
};

const str = (v: unknown) => (typeof v === 'string' ? v.trim() : '');
const strs = (v: unknown) => (Array.isArray(v) ? v.map(str).filter(Boolean) : []);
const bare = (v: string) => v.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase().replace(/[^A-Z]/g, '');

/**
 * Lit une carte mentale (réponse du backend, ou JSON collé dans l'aperçu admin). Accepte la carte seule, ou
 * enveloppée dans `{ sheet }`. Renvoie null si elle est inexploitable.
 */
export const parseMindCard = (value: unknown): MindCard | null => {
  if (!value || typeof value !== 'object') return null;
  const raw = ('sheet' in value && (value as { sheet?: unknown }).sheet ? (value as { sheet: unknown }).sheet : value) as Record<string, unknown>;
  const title = str(raw.title);
  const branches = (Array.isArray(raw.branches) ? raw.branches : [])
    .map((b): Branch | null => {
      const branch = (b ?? {}) as Record<string, unknown>;
      const rubric = RUBRICS.find((r) => bare(r) === bare(str(branch.rubric)));
      const blocks = sanitizeBlocks(branch.blocks);
      return rubric && blocks.length > 0 ? { rubric, blocks } : null;
    })
    .filter((b): b is Branch => b !== null);
  if (!title || branches.length === 0) return null;
  const anchor = (raw.anchor ?? {}) as Record<string, unknown>;
  const icon = ANCHOR_ICONS.find((i) => i === str(anchor.icon)) ?? 'lightbulb';
  const we = (raw.worked_example ?? {}) as Record<string, unknown>;
  const worked = str(we.statement) && str(we.answer) ? { statement: str(we.statement), steps: strs(we.steps), answer: str(we.answer) } : undefined;
  return {
    title,
    anchor: { icon, object: str(anchor.object) || undefined, phrase: str(anchor.phrase) || undefined },
    branches,
    worked_example: worked,
    alerts: strs(raw.alerts).slice(0, 2),
    to_remember: strs(raw.to_remember),
    key_terms: strs(raw.key_terms),
  };
};
