import { Check } from 'lucide-react';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { cn } from '@/lib/utils';
import type { Subject } from '@/lib/api/types';

interface SubjectPickerProps {
  offered: { subject: Subject; defaultSelected: boolean }[];
  selected: string[];
  onChange: (codes: string[]) => void;
}

/** Choix des matières suivies parmi le programme de la classe (les spécialités sont signalées). */
const SubjectPicker = ({ offered, selected, onChange }: SubjectPickerProps) => {
  const toggle = (code: string) =>
    onChange(selected.includes(code) ? selected.filter((c) => c !== code) : [...selected, code]);

  return (
    <div className="grid gap-2">
      {offered.map(({ subject, defaultSelected }) => {
        const isSelected = selected.includes(subject.code);
        return (
          <button
            key={subject.code}
            type="button"
            onClick={() => toggle(subject.code)}
            aria-pressed={isSelected}
            className={cn(
              'flex items-center gap-3 rounded-2xl border px-3 py-2.5 text-left transition-colors',
              isSelected ? 'border-primary bg-primary/5' : 'border-border bg-card',
            )}
          >
            <SubjectBadge subject={subject} size="sm" />
            <span className="flex-1 text-sm text-foreground">
              {subject.label}
              {!defaultSelected && <span className="ml-2 text-xs text-muted-foreground">spécialité / option</span>}
            </span>
            <span
              className={cn(
                'flex h-5 w-5 items-center justify-center rounded-full border',
                isSelected ? 'border-primary bg-primary text-primary-foreground' : 'border-border',
              )}
            >
              {isSelected && <Check className="h-3 w-3" />}
            </span>
          </button>
        );
      })}
    </div>
  );
};

export default SubjectPicker;
