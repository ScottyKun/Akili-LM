import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Save } from 'lucide-react';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { legalTypeLabel } from '@/hooks/api/useLegal';
import { useAllLegalDocuments, useGameRules, useLevels, usePublishLegalDocument, useSaveLevels, useUpdateGameRule } from '@/hooks/api/useAdmin';
import type { LegalDocumentType, Level } from '@/lib/api/types';
import { card, input, notify } from './admin-ui';

export const RulesEditor = () => {
  const { data: rules, isLoading, error } = useGameRules();
  const update = useUpdateGameRule();
  const [values, setValues] = useState<Record<string, number>>({});
  useEffect(() => rules && setValues(Object.fromEntries(rules.map((r) => [r.key, r.value]))), [rules]);
  if (isLoading) return <LoadingBlock />;
  if (error || !rules) return <ErrorBlock error={error} />;
  return (
    <div className={card}>
      {rules.map((rule) => (
        <div key={rule.key} className="flex flex-wrap items-center gap-3 border-b border-border py-3 last:border-0">
          <div className="min-w-48 flex-1">
            <p className="text-sm text-foreground">{rule.description}</p>
            <p className="text-xs text-muted-foreground">
              Par défaut {rule.defaultValue} · entre {rule.min} et {rule.max}
            </p>
          </div>
          <input type="number" min={rule.min} max={rule.max} className={`${input} w-24`} value={values[rule.key] ?? rule.value}
            onChange={(e) => setValues({ ...values, [rule.key]: Number(e.target.value) })} aria-label={rule.description} />
          <button type="button" className="rounded-full bg-primary p-2 text-primary-foreground" aria-label="Enregistrer"
            onClick={() => update.mutate({ key: rule.key, value: values[rule.key] }, notify)}>
            <Save className="h-4 w-4" />
          </button>
        </div>
      ))}
    </div>
  );
};

export const LevelsEditor = () => {
  const { data, isLoading, error } = useLevels();
  const save = useSaveLevels();
  const [levels, setLevels] = useState<Level[]>([]);
  useEffect(() => data && setLevels(data), [data]);
  if (isLoading) return <LoadingBlock />;
  if (error || !data) return <ErrorBlock error={error} />;
  const set = (i: number, patch: Partial<Level>) => setLevels(levels.map((l, j) => (i === j ? { ...l, ...patch } : l)));
  return (
    <div className={`${card} space-y-2`}>
      {levels.map((level, i) => (
        <div key={i} className="flex items-center gap-2">
          <span className="w-16 text-sm text-muted-foreground">Niv. {i + 1}</span>
          <input className={`${input} flex-1`} value={level.title} onChange={(e) => set(i, { title: e.target.value })} aria-label="Titre" />
          <input type="number" className={`${input} w-28`} value={level.xpThreshold} onChange={(e) => set(i, { xpThreshold: Number(e.target.value) })} aria-label="Seuil XP" />
          <span className="text-xs text-muted-foreground">XP</span>
        </div>
      ))}
      <div className="flex gap-2 pt-2">
        <button type="button" className="rounded-full bg-secondary px-3 py-2 text-sm"
          onClick={() => setLevels([...levels, { level: levels.length + 1, title: 'Nouveau niveau', xpThreshold: (levels.at(-1)?.xpThreshold ?? 0) + 500 }])}>
          + Niveau
        </button>
        {levels.length > 1 && (
          <button type="button" className="rounded-full bg-secondary px-3 py-2 text-sm" onClick={() => setLevels(levels.slice(0, -1))}>
            − Dernier
          </button>
        )}
        <button type="button" className="ml-auto rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground"
          onClick={() => save.mutate(levels.map((l, i) => ({ ...l, level: i + 1 })), notify)}>
          Enregistrer la grille
        </button>
      </div>
    </div>
  );
};

export const LegalEditor = () => {
  const { data: docs, isLoading, error } = useAllLegalDocuments();
  const publish = usePublishLegalDocument();
  const [form, setForm] = useState({ type: 'TERMS' as LegalDocumentType, version: '', title: '', content: '' });
  const latest = useMemo(() => docs?.find((d) => d.type === form.type), [docs, form.type]);
  useEffect(() => {
    if (latest) setForm((f) => ({ ...f, title: latest.title, content: latest.content }));
  }, [latest]);
  if (isLoading) return <LoadingBlock />;
  if (error || !docs) return <ErrorBlock error={error} />;
  return (
    <div className="space-y-4">
      <div className={card}>
        <p className="mb-2 text-sm font-semibold">Historique</p>
        <ul className="space-y-1 text-sm">
          {docs.map((d) => (
            <li key={d.id}>
              <Link to={`/legal/${d.id}`} className="text-primary underline">{legalTypeLabel[d.type]}</Link>{' '}
              <span className="text-muted-foreground">v{d.version} · {new Date(d.publishedAt).toLocaleDateString('fr-FR')}</span>
            </li>
          ))}
        </ul>
      </div>
      <div className={`${card} space-y-3`}>
        <p className="text-sm font-semibold">Publier une nouvelle version</p>
        <p className="text-xs text-muted-foreground">Une fois publiée, tous les comptes devront l’accepter à leur prochaine connexion.</p>
        <div className="flex flex-wrap gap-2">
          <select className={input} value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value as LegalDocumentType })}>
            {(Object.keys(legalTypeLabel) as LegalDocumentType[]).map((t) => (
              <option key={t} value={t}>{legalTypeLabel[t]}</option>
            ))}
          </select>
          <input className={`${input} w-28`} placeholder={`après ${latest?.version ?? '—'}`} value={form.version} onChange={(e) => setForm({ ...form, version: e.target.value })} aria-label="Version" />
          <input className={`${input} flex-1`} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} aria-label="Titre" />
        </div>
        <textarea className={`${input} h-64 w-full font-mono`} value={form.content} onChange={(e) => setForm({ ...form, content: e.target.value })} aria-label="Contenu (Markdown)" />
        <button type="button" disabled={!form.version.trim()} className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
          onClick={() => window.confirm('Publier et redemander l’accord à tous les comptes ?') &&
            publish.mutate(form, { ...notify, onSuccess: () => { notify.onSuccess(); setForm({ ...form, version: '' }); } })}>
          Publier
        </button>
      </div>
    </div>
  );
};

