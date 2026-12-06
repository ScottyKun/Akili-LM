import { RotateCcw } from 'lucide-react';
import { toast } from 'sonner';
import { Switch } from '@/components/ui/switch';
import { Slider } from '@/components/ui/slider';
import { errorMessage } from '@/lib/error-message';
import { valueLabels } from '@/lib/reading';
import { cn } from '@/lib/utils';
import type { ReadingPreferences } from '@/lib/api/types';
import { useReadingPreferences, useResetReadingPreferences, useUpdateReadingPreferences } from '@/hooks/api/useReadingPreferences';
import RichText from '@/components/blocks/RichText';

type Setting = ReadingPreferences['editable'][number];

const unit = (key: string) => (key === 'font_scale' ? ' %' : key === 'word_by_word_speed' ? ' mots/min' : '');
const step = (key: string) => (key === 'font_scale' ? 5 : 10);

/**
 * « Mes réglages de lecture » : proposé à tous les élèves, avec les mêmes options pour tout le monde.
 * Les valeurs de départ peuvent avoir été pré-réglées, ce que l'écran ne mentionne pas.
 */
const ReadingSettingsPanel = () => {
  const { data } = useReadingPreferences(true);
  const update = useUpdateReadingPreferences();
  const reset = useResetReadingPreferences();

  if (!data) return null;

  const change = (key: string, value: string) => update.mutate({ [key]: value }, { onError: (e) => toast.error(errorMessage(e)) });

  const control = (s: Setting) => {
    if (s.valueType === 'BOOL') {
      return <Switch checked={s.value === true} onCheckedChange={(v) => change(s.key, String(v))} aria-label={s.label} />;
    }
    if (s.valueType === 'ENUM') {
      return (
        <div className="flex flex-wrap gap-1.5" role="radiogroup" aria-label={s.label}>
          {s.allowedValues?.map((v) => (
            <button
              key={v}
              type="button"
              role="radio"
              aria-checked={s.value === v}
              onClick={() => change(s.key, v)}
              className={cn(
                'rounded-full border px-3 py-1.5 text-xs font-medium',
                s.value === v ? 'border-primary bg-primary text-primary-foreground' : 'border-border bg-card text-foreground',
              )}
              style={s.key === 'font_family' && v !== 'system' ? { fontFamily: `'${valueLabels[v]}', sans-serif` } : undefined}
            >
              {valueLabels[v] ?? v}
            </button>
          ))}
        </div>
      );
    }
    const value = typeof s.value === 'number' ? s.value : Number(s.value);
    return (
      <div className="flex w-full items-center gap-3 sm:w-56">
        <Slider
          defaultValue={[value]}
          key={value}
          min={s.min ?? 0}
          max={s.max ?? 100}
          step={step(s.key)}
          onValueCommit={([v]) => change(s.key, String(v))}
          aria-label={s.label}
        />
        <span className="w-24 shrink-0 text-right text-xs text-muted-foreground">
          {value}
          {unit(s.key)}
        </span>
      </div>
    );
  };

  return (
    <div className="space-y-4">
      <p className="rounded-2xl bg-card px-4 py-3 text-foreground">
        <RichText text="Exemple : la moitié de 24,5 est 12,25." />
      </p>
      <ul className="divide-y divide-border">
        {data.editable.map((s) => (
          <li key={s.key} className="flex flex-wrap items-center justify-between gap-3 py-3">
            <div className="min-w-0">
              <p className="text-sm font-medium text-foreground">{s.label}</p>
              {s.description && <p className="text-xs text-muted-foreground">{s.description}</p>}
            </div>
            {control(s)}
          </li>
        ))}
      </ul>
      {data.editable.some((s) => s.custom) && (
        <button
          type="button"
          onClick={() => reset.mutate(undefined, { onError: (e) => toast.error(errorMessage(e)) })}
          className="flex items-center gap-2 text-sm font-medium text-primary"
        >
          <RotateCcw className="h-4 w-4" /> Revenir aux réglages de départ
        </button>
      )}
    </div>
  );
};

export default ReadingSettingsPanel;
