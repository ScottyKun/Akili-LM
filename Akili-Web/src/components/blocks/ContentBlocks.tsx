import { useState, type ReactNode } from 'react';
import { BookA, ChevronDown, Lightbulb, ListOrdered, MessageCircle, ShieldCheck, TextCursorInput } from 'lucide-react';
import { cn } from '@/lib/utils';
import { readingStyle } from '@/lib/reading';
import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';
import RichText from './RichText';
import ReadAloudButton from './ReadAloudButton';
import ReadingRuler from './ReadingRuler';
import WordByWordReader from './WordByWordReader';
import { blockText, grammarLabels, roleColor, type ContentBlock, type GrammarRole } from './types';

const circled = ['①', '②', '③', '④', '⑤', '⑥', '⑦', '⑧', '⑨', '⑩', '⑪', '⑫'];

/** Boutons d'aide à la lecture d'un bloc, selon les réglages (mot à mot, écoute). */
const BlockTools = ({ text }: { text: string }) => {
  const { wordByWord, textToSpeech } = useReadingSettings();
  const [reading, setReading] = useState(false);
  if (!wordByWord && !textToSpeech) return null;
  return (
    <div className="flex shrink-0 items-center gap-0.5">
      {wordByWord && (
        <>
          <button
            type="button"
            onClick={() => setReading(true)}
            aria-label="Lire mot à mot"
            title="Lire mot à mot"
            className="flex h-8 w-8 items-center justify-center rounded-full text-muted-foreground hover:bg-background/70 hover:text-foreground"
          >
            <TextCursorInput className="h-4 w-4" />
          </button>
          <WordByWordReader text={text} open={reading} onOpenChange={setReading} />
        </>
      )}
      {textToSpeech && <ReadAloudButton text={text} />}
    </div>
  );
};

const Frame = ({
  icon,
  label,
  tone,
  text,
  children,
}: {
  icon?: ReactNode;
  label?: string;
  tone: string;
  text: string;
  children: ReactNode;
}) => (
  <section className={cn('rounded-2xl px-4 py-3', tone)}>
    <div className="flex items-start gap-2">
      <div className="min-w-0 flex-1">
        {label && (
          <p className="mb-1 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
            {icon}
            {label}
          </p>
        )}
        {children}
      </div>
      <BlockTools text={text} />
    </div>
  </section>
);

/** « Ouvre l'œil : repère les unités. » → titre de l'étape en gras (2 à 5 mots avant les deux-points). */
const StepText = ({ text, keyTerms }: { text: string; keyTerms: string[] }) => {
  const match = /^([^:$]{2,40}?)\s*:\s+(.+)$/s.exec(text);
  if (!match || match[1].trim().split(/\s+/).length > 5) return <RichText text={text} keyTerms={keyTerms} />;
  return (
    <>
      <strong className="font-semibold">{match[1].trim()}</strong> : <RichText text={match[2]} keyTerms={keyTerms} />
    </>
  );
};

/** Étapes ① ② ③ ; avec « un bloc à la fois », elles se dévoilent une par une. */
const Steps = ({ items, title, keyTerms }: { items: string[]; title?: string; keyTerms: string[] }) => {
  const { oneBlockAtATime } = useReadingSettings();
  const [shown, setShown] = useState(1);
  const visible = oneBlockAtATime ? items.slice(0, shown) : items;
  return (
    <>
      {title && <p className="mb-2 font-semibold text-foreground"><RichText text={title} keyTerms={keyTerms} /></p>}
      <ol className="space-y-2">
        {visible.map((item, i) => (
          <li key={i} className="flex gap-2">
            <span className="shrink-0 text-lg font-bold leading-snug text-primary" aria-hidden>
              {circled[i] ?? `${i + 1}.`}
            </span>
            <span className="text-foreground">
              <span className="sr-only">Étape {i + 1}. </span>
              <StepText text={item} keyTerms={keyTerms} />
            </span>
          </li>
        ))}
      </ol>
      {oneBlockAtATime && shown < items.length && (
        <button
          type="button"
          onClick={() => setShown((n) => n + 1)}
          className="mt-3 rounded-full bg-primary px-4 py-1.5 text-sm font-semibold text-primary-foreground"
        >
          Étape suivante
        </button>
      )}
    </>
  );
};

const Annotated = ({ segments }: { segments: { text: string; role?: GrammarRole | null }[] }) => (
  <p className="text-lg leading-[2.4] text-foreground">
    {segments.map((s, i) => {
      if (!s.role) return <span key={i}>{s.text}</span>;
      const color = roleColor(s.role);
      const mark = grammarLabels[s.role].mark;
      const underline = s.role === 'complement' || s.role === 'adjective';
      return (
        <span key={i} className="relative inline-block font-semibold" style={{ color }} title={grammarLabels[s.role].label}>
          {mark && (
            <span className="absolute -top-3 left-1/2 -translate-x-1/2 text-[0.65em] leading-none" aria-hidden>
              {mark}
            </span>
          )}
          <span style={underline ? { textDecoration: 'underline', textDecorationThickness: '2px', textUnderlineOffset: '4px' } : undefined}>
            {s.text}
          </span>
          <span className="sr-only"> ({grammarLabels[s.role].label})</span>
        </span>
      );
    })}
  </p>
);

/** Un bloc de contenu généré. */
export const Block = ({ block, keyTerms = [] }: { block: ContentBlock; keyTerms?: string[] }) => {
  const text = blockText(block);
  switch (block.type) {
    case 'paragraph':
      return (
        <Frame tone="bg-transparent px-0" text={text}>
          <p className="text-foreground"><RichText text={block.text} keyTerms={keyTerms} /></p>
        </Frame>
      );
    case 'definition':
      return (
        <Frame tone="bg-[hsl(var(--block-definition))]" icon={<BookA className="h-3.5 w-3.5" />} label="Le mot" text={text}>
          <p className="text-foreground">
            <strong className="font-semibold">{block.term}</strong> : <RichText text={block.text} keyTerms={keyTerms} />
          </p>
        </Frame>
      );
    case 'steps':
      return (
        <Frame tone="bg-card border border-border" icon={<ListOrdered className="h-3.5 w-3.5" />} label="Étapes" text={text}>
          <Steps items={block.items} title={block.title} keyTerms={keyTerms} />
        </Frame>
      );
    case 'example':
      return (
        <Frame tone="bg-[hsl(var(--block-example))]" icon={<Lightbulb className="h-3.5 w-3.5" />} label="Exemple" text={text}>
          <p className="text-foreground"><RichText text={block.text} keyTerms={keyTerms} /></p>
        </Frame>
      );
    case 'reminder':
      return (
        <Frame tone="bg-[hsl(var(--block-reminder))] rounded-bl-sm" icon={<MessageCircle className="h-3.5 w-3.5" />} label="Rappel" text={text}>
          <p className="text-foreground"><RichText text={block.text} keyTerms={keyTerms} /></p>
        </Frame>
      );
    case 'tip':
      return (
        <Frame tone="bg-[hsl(var(--block-tip))]" icon={<ShieldCheck className="h-3.5 w-3.5" />} label="Astuce" text={text}>
          <p className="text-foreground"><RichText text={block.text} keyTerms={keyTerms} /></p>
        </Frame>
      );
    case 'table':
      return (
        <Frame tone="bg-card border border-border" label={block.title} text={text}>
          <div className="overflow-x-auto">
            <table className="w-full border-collapse text-center">
              <thead>
                <tr>
                  {block.columns.map((c, i) => (
                    <th key={i} className="border border-border bg-secondary px-3 py-1.5 font-semibold text-foreground">
                      <RichText text={c} />
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {block.rows.map((row, r) => (
                  <tr key={r}>
                    {row.map((cell, c) => (
                      <td key={c} className="border border-border px-3 py-1.5 text-foreground">
                        <RichText text={cell} keyTerms={keyTerms} />
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Frame>
      );
    case 'annotated':
      return (
        <Frame tone="bg-card border border-border" text={text}>
          <Annotated segments={block.segments} />
        </Frame>
      );
    default:
      return null;
  }
};

/**
 * Liste de blocs. Avec « un bloc à la fois », les blocs se dévoilent l'un après l'autre.
 * Police, interligne et espacements sont posés sur le conteneur (utile quand ils ne s'appliquent pas à toute la page).
 */
export const ContentBlocks = ({ blocks, keyTerms = [] }: { blocks: ContentBlock[]; keyTerms?: string[] }) => {
  const settings = useReadingSettings();
  const [shown, setShown] = useState(1);
  const visible = settings.oneBlockAtATime ? blocks.slice(0, shown) : blocks;
  return (
    <ReadingRuler>
      <div className="space-y-3" style={readingStyle(settings)}>
        {visible.map((block, i) => (
          <Block key={i} block={block} keyTerms={keyTerms} />
        ))}
        {settings.oneBlockAtATime && shown < blocks.length && (
          <button
            type="button"
            onClick={() => setShown((n) => n + 1)}
            className="flex items-center gap-1.5 rounded-full border border-border bg-card px-4 py-2 text-sm font-semibold text-foreground"
          >
            <ChevronDown className="h-4 w-4" /> Continuer
          </button>
        )}
      </div>
    </ReadingRuler>
  );
};
