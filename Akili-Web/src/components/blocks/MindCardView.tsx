import type { CSSProperties } from 'react';
import {
  BookOpen,
  Clock,
  FlaskConical,
  Globe,
  Heart,
  Leaf,
  Lightbulb,
  Map,
  Music,
  Pencil,
  Pizza,
  Puzzle,
  Rocket,
  Ruler,
  Scale,
  Search,
  TrainFront,
  TriangleAlert,
  Waves,
  type LucideIcon,
} from 'lucide-react';
import { cn } from '@/lib/utils';
import { readingStyle } from '@/lib/reading';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';
import { Block } from './ContentBlocks';
import RichText from './RichText';
import ColorLegend from './ColorLegend';
import ReadAloudButton from './ReadAloudButton';
import { blockText, type AnchorIcon, type Branch, type GrammarRole, type MindCard } from './types';

const icons: Record<AnchorIcon, LucideIcon> = {
  clock: Clock,
  scale: Scale,
  pool: Waves,
  train: TrainFront,
  ruler: Ruler,
  pizza: Pizza,
  book: BookOpen,
  pencil: Pencil,
  globe: Globe,
  leaf: Leaf,
  lightbulb: Lightbulb,
  magnifier: Search,
  puzzle: Puzzle,
  rocket: Rocket,
  map: Map,
  flask: FlaskConical,
  music: Music,
  heart: Heart,
};

/** Une couleur vive par branche, dans l'ordre (variables --branch-n de index.css). */
const branchColor = (index: number) => `var(--branch-${(index % 5) + 1})`;
const circled = ['①', '②', '③', '④', '⑤', '⑥', '⑦', '⑧'];

const rolesIn = (card: MindCard): GrammarRole[] => {
  const roles = new Set<GrammarRole>();
  card.branches.forEach((b) =>
    b.blocks.forEach((block) => block.type === 'annotated' && block.segments.forEach((s) => s.role && roles.add(s.role))),
  );
  return [...roles];
};

/** Cadre au bout d'une branche : étiquette de rubrique + contenu ; la « tige » colorée pointe vers le centre. */
const BranchCard = ({
  branch,
  index,
  side,
  keyTerms,
  wide,
}: {
  branch: Branch;
  index: number;
  side: 'left' | 'right';
  keyTerms: string[];
  wide: boolean;
}) => {
  const color = branchColor(index);
  return (
    <section
      className={cn(
        'relative rounded-3xl border-2 bg-card p-4 shadow-sm',
        side === 'left' ? (wide ? 'border-r-[10px]' : 'lg:border-r-[10px]') : 'border-l-[10px]',
      )}
      style={{ borderColor: color } as CSSProperties}
      aria-label={branch.rubric}
    >
      <span
        aria-hidden
        className={cn('absolute top-8 h-2.5 w-7 rounded-full', wide ? 'block' : 'hidden lg:block', side === 'left' ? '-right-9' : '-left-9')}
        style={{ backgroundColor: color }}
      />
      <h2 className="mb-3 inline-block rounded-lg border-2 border-foreground bg-background px-3 py-1 text-lg font-bold uppercase tracking-wide text-foreground">
        {branch.rubric}
      </h2>
      <div className="space-y-2.5">
        {branch.blocks.map((block, i) => (
          <Block key={i} block={block} keyTerms={keyTerms} />
        ))}
      </div>
    </section>
  );
};

/**
 * Fiche de révision en carte mentale : une notion au centre (icône + titre), 3 à 5 branches autour, un exemple
 * résolu, 1 ou 2 alertes. Même présentation pour tous les élèves ; les réglages de lecture s'appliquent par-dessus.
 * Grand écran : branches à droite (la DÉFINITION en haut à droite) et à gauche du centre ; mobile : centre puis branches.
 */
export const MindCardView = ({
  card,
  subject,
  wide = false,
}: {
  card: MindCard;
  subject?: { label: string; color: string } | null;
  /** Toujours la mise en page « grand écran » (export PDF), quelle que soit la largeur de la fenêtre. */
  wide?: boolean;
}) => {
  const settings = useReadingSettings();
  const Icon = icons[card.anchor.icon] ?? Lightbulb;
  const keyTerms = card.key_terms;
  const accent = subject?.color ?? 'hsl(var(--primary))';
  const right = card.branches.map((b, i) => ({ b, i })).filter(({ i }) => i % 2 === 0);
  const left = card.branches.map((b, i) => ({ b, i })).filter(({ i }) => i % 2 === 1);
  const allText = [card.title, card.anchor.phrase, ...card.branches.flatMap((b) => b.blocks.map(blockText))].filter(Boolean).join('. ');

  const center = (
    <div
      className="flex flex-col items-center rounded-[2.5rem] border-4 bg-card px-5 py-6 text-center shadow-sm"
      style={{ borderColor: accent }}
    >
      <span
        className="mb-3 flex h-20 w-20 items-center justify-center rounded-full text-white"
        style={{ backgroundColor: accent }}
        aria-hidden
      >
        <Icon className="h-11 w-11" strokeWidth={2.2} />
      </span>
      <h1 className="text-[1.875rem] font-extrabold uppercase leading-tight text-foreground">{card.title}</h1>
      {card.anchor.phrase && (
        <p className="mt-2 rounded-2xl bg-secondary px-3 py-2 text-base text-foreground">
          <RichText text={card.anchor.phrase} keyTerms={keyTerms} />
        </p>
      )}
    </div>
  );
  const example = card.worked_example && (
    <section className="rounded-3xl bg-[hsl(var(--block-tip))] p-4 shadow-sm" aria-label="Exemple résolu">
      <h2 className="mb-2 text-lg font-bold uppercase tracking-wide text-foreground">Exemple résolu</h2>
      <p className="mb-3 rounded-2xl bg-card px-3 py-2 text-foreground">
        <RichText text={card.worked_example.statement} keyTerms={keyTerms} />
      </p>
      <ol className="space-y-2">
        {card.worked_example.steps.map((step, i) => (
          <li key={i} className="flex gap-2">
            <span className="shrink-0 text-lg font-bold leading-snug" style={{ color: branchColor(i) }} aria-hidden>
              {circled[i] ?? `${i + 1}.`}
            </span>
            <span className="text-foreground">
              <span className="sr-only">Étape {i + 1}. </span>
              <RichText text={step} keyTerms={keyTerms} />
            </span>
          </li>
        ))}
      </ol>
      <p className="mt-3 rounded-2xl border-2 border-foreground/70 bg-card px-3 py-2 font-semibold text-foreground">
        <RichText text={card.worked_example.answer} keyTerms={keyTerms} />
      </p>
    </section>
  );
  const alerts = card.alerts.length > 0 && (
    <section className="space-y-2" aria-label="Attention">
      {card.alerts.map((alert, i) => (
        <p key={i} className="flex items-start gap-2 rounded-2xl border-2 border-[var(--branch-2)] bg-card px-3 py-2 text-foreground">
          <TriangleAlert className="mt-0.5 h-5 w-5 shrink-0 text-[var(--branch-2)]" aria-hidden />
          <span>
            <span className="sr-only">Attention : </span>
            <RichText text={alert} keyTerms={keyTerms} />
          </span>
        </p>
      ))}
    </section>
  );

  return (
    <article
      className="space-y-4 rounded-[2rem] border-[6px] bg-background p-3 text-[1.0625rem] sm:p-5"
      style={{ ...readingStyle(settings), borderColor: accent }}
    >
      <header className="flex flex-wrap items-center justify-end gap-x-3 gap-y-1 text-right">
        {subject && <span className="italic text-muted-foreground">{subject.label}</span>}
        <span className="font-semibold text-foreground">{card.title}</span>
        {settings.textToSpeech && <ReadAloudButton text={allText} />}
      </header>

      <ColorLegend roles={rolesIn(card)} />

      {/* Mobile et tablette : centre, branches dans l'ordre, exemple résolu, alertes */}
      <div className={cn('space-y-4', wide ? 'hidden' : 'lg:hidden')}>
        {center}
        {card.branches.map((b, i) => (
          <BranchCard key={i} branch={b} index={i} side="right" keyTerms={keyTerms} wide={wide} />
        ))}
        {example}
        {alerts}
      </div>

      {/* Grand écran et impression : branches de part et d'autre du centre (DÉFINITION en haut à droite) */}
      <div className={cn('gap-x-12', wide ? 'grid grid-cols-[1fr_minmax(16rem,22rem)_1fr]' : 'hidden lg:grid lg:grid-cols-[1fr_minmax(16rem,22rem)_1fr]')}>
        <div className="col-start-2 row-start-1 space-y-4">
          {center}
          {example}
          {alerts}
        </div>
        <div className="col-start-3 row-start-1 space-y-4">
          {right.map(({ b, i }) => (
            <BranchCard key={i} branch={b} index={i} side="right" keyTerms={keyTerms} wide={wide} />
          ))}
        </div>
        <div className="col-start-1 row-start-1 space-y-4">
          {left.map(({ b, i }) => (
            <BranchCard key={i} branch={b} index={i} side="left" keyTerms={keyTerms} wide={wide} />
          ))}
        </div>
      </div>

      {card.to_remember.length > 0 && (
        <section className="rounded-3xl border-[3px] bg-card p-4" style={{ borderColor: accent }}>
          <h2 className="mb-2 text-lg font-bold uppercase tracking-wide text-foreground">À retenir</h2>
          <ul className="list-disc space-y-1 pl-5 text-foreground">
            {card.to_remember.map((line, i) => (
              <li key={i}>
                <RichText text={line} keyTerms={keyTerms} />
              </li>
            ))}
          </ul>
        </section>
      )}
    </article>
  );
};

export default MindCardView;
