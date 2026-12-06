import { useReadingSettings } from '@/contexts/ReadingPreferencesContext';
import { grammarLabels, roleColor, type GrammarRole } from './types';

const numberItems = [
  { label: 'centaines', color: 'var(--num-hundreds)' },
  { label: 'dizaines', color: 'var(--num-tens)' },
  { label: 'unités', color: 'var(--num-units)' },
  { label: 'virgule', color: 'var(--num-comma)' },
  { label: 'après la virgule', color: 'var(--num-decimal)' },
];

/** Légende « Mes couleurs » : code des chiffres (si actif) et des fonctions grammaticales présentes. */
const ColorLegend = ({ roles = [] }: { roles?: GrammarRole[] }) => {
  const { numberColorCode } = useReadingSettings();
  if (!numberColorCode && roles.length === 0) return null;
  return (
    <aside className="rounded-2xl border border-border bg-card px-4 py-3 text-sm" aria-label="Mes couleurs">
      <p className="mb-1 font-semibold text-foreground">Mes couleurs</p>
      <div className="flex flex-wrap gap-x-4 gap-y-1">
        {numberColorCode &&
          numberItems.map((item) => (
            <span key={item.label} className="flex items-center gap-1.5">
              <span className="h-3 w-3 rounded-full" style={{ backgroundColor: item.color }} />
              {item.label}
            </span>
          ))}
        {numberColorCode && (
          <span className="flex items-center gap-1.5">
            <span className="h-3 w-5 rounded" style={{ backgroundColor: 'var(--num-thousands-bg)' }} />
            mille
          </span>
        )}
        {roles.map((role) => (
          <span key={role} className="flex items-center gap-1.5">
            <span className="h-3 w-3 rounded-full" style={{ backgroundColor: roleColor(role) }} />
            {grammarLabels[role].label}
          </span>
        ))}
      </div>
    </aside>
  );
};

export default ColorLegend;
