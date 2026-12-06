import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, EyeOff, History } from 'lucide-react';
import { toast } from 'sonner';
import { TeacherShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { Switch } from '@/components/ui/switch';
import { errorMessage } from '@/lib/error-message';
import { valueLabels } from '@/lib/reading';
import { cn } from '@/lib/utils';
import type { AdaptationCatalog, AdaptationParameter } from '@/lib/api/types';
import {
  useAdaptationCatalog,
  useAdaptationHistory,
  useSaveStudentAdaptation,
  useStudentAdaptation,
} from '@/hooks/api/useTeacher';

const card = 'rounded-3xl border border-border bg-card p-5';
const control = 'rounded-xl border border-border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-ring';

const display = (parameter: AdaptationParameter, value: string | undefined) => {
  if (value === undefined) return '—';
  if (parameter.valueType === 'BOOL') return value === 'true' ? 'Oui' : 'Non';
  if (parameter.valueType === 'ENUM') return valueLabels[value] ?? value;
  return parameter.key === 'font_scale' ? `${value} %` : value;
};

/** Provenance lisible d'une valeur calculée. */
const sourceLabel = (source: string | undefined, catalog: AdaptationCatalog | undefined) => {
  if (!source || source === 'DEFAULT') return 'par défaut';
  if (source === 'TEACHER') return 'ton réglage';
  if (source === 'STUDENT') return 'choisi par l’élève';
  const [kind, code] = source.split(':');
  if (kind === 'FAMILY') return catalog?.families.find((f) => f.code === code)?.label ?? code;
  const profile = catalog?.families.flatMap((f) => f.profiles).find((p) => p.code === code);
  return profile?.label ?? code;
};

const ParameterControl = ({
  parameter,
  value,
  onChange,
}: {
  parameter: AdaptationParameter;
  value: string;
  onChange: (value: string) => void;
}) => {
  if (parameter.valueType === 'BOOL') {
    return (
      <select value={value} onChange={(e) => onChange(e.target.value)} className={control} aria-label={parameter.label}>
        <option value="">Automatique</option>
        <option value="true">Oui</option>
        <option value="false">Non</option>
      </select>
    );
  }
  if (parameter.valueType === 'ENUM') {
    return (
      <select value={value} onChange={(e) => onChange(e.target.value)} className={control} aria-label={parameter.label}>
        <option value="">Automatique</option>
        {parameter.allowedValues?.map((v) => (
          <option key={v} value={v}>
            {valueLabels[v] ?? v}
          </option>
        ))}
      </select>
    );
  }
  return (
    <input
      type="number"
      value={value}
      min={parameter.min ?? undefined}
      max={parameter.max ?? undefined}
      onChange={(e) => onChange(e.target.value)}
      placeholder="Auto"
      aria-label={parameter.label}
      className={cn(control, 'w-24')}
    />
  );
};

/**
 * Profil d'adaptation d'un élève, saisi par l'enseignant spécialisé : activation, besoins, réglages fins.
 * Les valeurs « actuelles » sont calculées par le backend (même calcul que pour l'IA) et se mettent à jour à
 * l'enregistrement.
 */
const TeacherStudent = () => {
  const { userId } = useParams();
  const navigate = useNavigate();
  const { data, isLoading, error, refetch } = useStudentAdaptation(userId);
  const { data: catalog } = useAdaptationCatalog(userId);
  const save = useSaveStudentAdaptation(userId);
  const [showHistory, setShowHistory] = useState(false);
  const { data: history } = useAdaptationHistory(userId, showHistory);

  const [enabled, setEnabled] = useState(false);
  const [profiles, setProfiles] = useState<string[]>([]);
  const [overrides, setOverrides] = useState<Record<string, string>>({});

  useEffect(() => {
    if (data) {
      setEnabled(data.enabled);
      setProfiles(data.profiles);
      setOverrides(data.overrides);
    }
  }, [data]);

  const effective = useMemo(() => new Map(data?.effective.map((e) => [e.key, e]) ?? []), [data]);
  const dirty =
    !!data &&
    (enabled !== data.enabled ||
      [...profiles].sort().join() !== [...data.profiles].sort().join() ||
      JSON.stringify(Object.entries(overrides).filter(([, v]) => v !== '').sort()) !==
        JSON.stringify(Object.entries(data.overrides).sort()));

  const back = (
    <button
      type="button"
      onClick={() => navigate('/enseignant')}
      aria-label="Retour à mes élèves"
      className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm"
    >
      <ArrowLeft className="h-4 w-4" />
    </button>
  );

  if (isLoading) return <TeacherShell><LoadingBlock /></TeacherShell>;
  if (error || !data) {
    return (
      <TeacherShell>
        <div className="mb-4">{back}</div>
        <ErrorBlock error={error} onRetry={() => refetch()} />
      </TeacherShell>
    );
  }

  const toggleProfile = (code: string) =>
    setProfiles((current) => (current.includes(code) ? current.filter((c) => c !== code) : [...current, code]));

  const submit = () =>
    save.mutate(
      {
        enabled,
        profiles,
        overrides: Object.fromEntries(Object.entries(overrides).filter(([, v]) => v.trim() !== '')),
      },
      {
        onSuccess: () => toast.success('Profil enregistré'),
        onError: (e) => toast.error(errorMessage(e)),
      },
    );

  const groups: { title: string; hint: string; scopes: AdaptationParameter['scope'][] }[] = [
    { title: 'Affichage', hint: 'Ce que l’élève voit à l’écran. Il peut ensuite ajuster police, taille et interligne.', scopes: ['FRONT'] },
    { title: 'Quiz et contenus générés', hint: 'Règles suivies par l’IA pour les fiches, le chat et les quiz.', scopes: ['BOTH', 'AI'] },
  ];

  return (
    <TeacherShell>
      <div className="mb-5 flex items-center gap-3">
        {back}
        <div className="min-w-0">
          <h1 className="truncate text-xl font-semibold text-foreground">{data.firstName ?? 'Sans prénom'}</h1>
          <p className="truncate text-xs text-muted-foreground">
            {data.gradeCode ?? 'Classe non renseignée'}
            {data.updatedAt && ` · modifié le ${new Date(data.updatedAt).toLocaleDateString('fr-FR')}`}
          </p>
        </div>
      </div>

      <div className="space-y-4">
        <p className="flex items-start gap-2 rounded-2xl bg-muted px-4 py-3 text-xs text-muted-foreground">
          <EyeOff className="mt-0.5 h-4 w-4 shrink-0" />
          L’élève ne voit jamais ces informations ni qu’il reçoit une adaptation : ses écrans sont les mêmes que ceux de sa
          classe. Il voit seulement ses réglages de lecture.
        </p>

        <section className={`${card} flex items-center justify-between gap-4`}>
          <div>
            <h2 className="text-sm font-semibold text-foreground">Adapter les contenus</h2>
            <p className="text-xs text-muted-foreground">Fiches, résumés, chat et quiz suivent les besoins cochés ci-dessous.</p>
          </div>
          <Switch checked={enabled} onCheckedChange={setEnabled} aria-label="Adapter les contenus" />
        </section>

        <section className={`${card} space-y-4`}>
          <h2 className="text-sm font-semibold text-foreground">Besoins</h2>
          {!catalog && <LoadingBlock />}
          {catalog?.families.map((family) => (
            <fieldset key={family.code} className="space-y-2">
              <legend className="mb-1 text-xs font-semibold uppercase tracking-wide text-muted-foreground">{family.label}</legend>
              <div className="grid gap-2 sm:grid-cols-2">
                {family.profiles.map((p) => {
                  const checked = profiles.includes(p.code);
                  return (
                    <label
                      key={p.code}
                      className={cn(
                        'flex cursor-pointer items-start gap-3 rounded-2xl border px-3 py-2.5 transition-colors',
                        checked ? 'border-primary bg-primary/5' : 'border-border hover:bg-secondary',
                      )}
                    >
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={() => toggleProfile(p.code)}
                        className="mt-0.5 h-4 w-4 shrink-0 accent-primary"
                      />
                      <span>
                        <span className="block text-sm font-medium text-foreground">{p.label}</span>
                        {p.description && <span className="block text-xs text-muted-foreground">{p.description}</span>}
                      </span>
                    </label>
                  );
                })}
              </div>
            </fieldset>
          ))}
          {enabled && profiles.length === 0 && (
            <p className="text-xs text-destructive">Coche au moins un besoin pour activer l’adaptation.</p>
          )}
        </section>

        {catalog &&
          groups.map((group) => {
            const parameters = catalog.parameters.filter((p) => group.scopes.includes(p.scope));
            if (parameters.length === 0) return null;
            return (
              <section key={group.title} className={`${card} space-y-3`}>
                <div>
                  <h2 className="text-sm font-semibold text-foreground">{group.title}</h2>
                  <p className="text-xs text-muted-foreground">{group.hint}</p>
                </div>
                <ul className="divide-y divide-border">
                  {parameters.map((p) => {
                    const current = effective.get(p.key);
                    return (
                      <li key={p.key} className="flex flex-wrap items-center justify-between gap-2 py-2.5">
                        <div className="min-w-0">
                          <p className="text-sm text-foreground">{p.label}</p>
                          <p className="text-xs text-muted-foreground">
                            Actuellement : {display(p, current?.value)} ({sourceLabel(current?.source, catalog)})
                          </p>
                        </div>
                        <ParameterControl
                          parameter={p}
                          value={overrides[p.key] ?? ''}
                          onChange={(value) => setOverrides((o) => ({ ...o, [p.key]: value }))}
                        />
                      </li>
                    );
                  })}
                </ul>
                <p className="text-[11px] text-muted-foreground">
                  « Automatique » garde la valeur calculée à partir des besoins cochés. Les valeurs actuelles se mettent à
                  jour à l’enregistrement.
                </p>
              </section>
            );
          })}

        <div className="sticky bottom-20 z-10 flex justify-end md:bottom-4">
          <button
            type="button"
            onClick={submit}
            disabled={!dirty || save.isPending || (enabled && profiles.length === 0)}
            className="rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground shadow-md disabled:opacity-50"
          >
            {save.isPending ? 'Enregistrement…' : 'Enregistrer'}
          </button>
        </div>

        <section className={card}>
          <button
            type="button"
            onClick={() => setShowHistory((v) => !v)}
            className="flex w-full items-center gap-2 text-sm font-semibold text-foreground"
            aria-expanded={showHistory}
          >
            <History className="h-4 w-4" /> Historique des modifications
          </button>
          {showHistory && (
            <ul className="mt-3 space-y-2 text-xs text-muted-foreground">
              {history?.length === 0 && <li>Aucune modification enregistrée.</li>}
              {history?.map((h, i) => (
                <li key={i} className="rounded-xl bg-muted px-3 py-2">
                  <span className="font-medium text-foreground">{new Date(h.changedAt).toLocaleString('fr-FR')}</span>
                  {h.changedBy && ` · ${h.changedBy}`}
                  <br />
                  {h.enabled ? 'Adaptation active' : 'Adaptation désactivée'}
                  {h.profiles.length > 0 &&
                    ` · ${h.profiles
                      .map((code) => catalog?.families.flatMap((f) => f.profiles).find((p) => p.code === code)?.label ?? code)
                      .join(', ')}`}
                  {Object.keys(h.overrides).length > 0 &&
                    ` · réglages : ${Object.entries(h.overrides)
                      .map(([k, v]) => {
                        const p = catalog?.parameters.find((x) => x.key === k);
                        return p ? `${p.label} = ${display(p, v)}` : `${k} = ${v}`;
                      })
                      .join(', ')}`}
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </TeacherShell>
  );
};

export default TeacherStudent;
