import { useEffect, useState } from 'react';
import { ChevronDown, ChevronUp, Plus, Save, Trash2 } from 'lucide-react';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { Switch } from '@/components/ui/switch';
import { useDeleteGrade, useDeleteSubject, useSaveCurriculum, useSaveGrade, useSaveSubject } from '@/hooks/api/useAdmin';
import { subjectIconNames } from '@/lib/subject-icons';
import type { Grade, Subject } from '@/lib/api/types';
import { card, input, notify } from './admin-ui';

/** Déplacement d'une ligne : {@code undefined} pour une flèche quand la ligne est déjà en haut ou en bas. */
export interface Move {
  up?: () => void;
  down?: () => void;
  busy?: boolean;
}

const MoveButtons = ({ move, name }: { move: Move; name: string }) => (
  <div className="flex flex-col">
    <button type="button" className="rounded-md p-0.5 text-muted-foreground hover:bg-muted hover:text-foreground disabled:opacity-30"
      disabled={!move.up || move.busy} onClick={move.up} aria-label={`Monter ${name}`}>
      <ChevronUp className="h-4 w-4" />
    </button>
    <button type="button" className="rounded-md p-0.5 text-muted-foreground hover:bg-muted hover:text-foreground disabled:opacity-30"
      disabled={!move.down || move.busy} onClick={move.down} aria-label={`Descendre ${name}`}>
      <ChevronDown className="h-4 w-4" />
    </button>
  </div>
);

export const SubjectRow = ({ initial, isNew, onSaved, move }: { initial: Subject; isNew?: boolean; onSaved?: () => void; move?: Move }) => {
  const [subject, setSubject] = useState(initial);
  const save = useSaveSubject();
  const remove = useDeleteSubject();
  useEffect(() => setSubject(initial), [initial]);
  const set = <K extends keyof Subject>(key: K, value: Subject[K]) => setSubject((s) => ({ ...s, [key]: value }));

  return (
    <div className="flex flex-wrap items-center gap-2 border-b border-border py-3 last:border-0">
      {move ? <MoveButtons move={move} name={initial.label} /> : <span className="w-5" />}
      <SubjectBadge subject={subject} size="sm" />
      <input className={`${input} min-w-40 flex-1`} placeholder={isNew ? 'Nouvelle matière' : 'Libellé'} value={subject.label}
        onChange={(e) => set('label', e.target.value)} aria-label="Libellé" />
      <select className={input} value={subject.icon} onChange={(e) => set('icon', e.target.value)} aria-label="Icône">
        {subjectIconNames.map((name) => (
          <option key={name} value={name}>
            {name}
          </option>
        ))}
      </select>
      <input type="color" className="h-9 w-12 rounded-lg border border-border" value={subject.color} onChange={(e) => set('color', e.target.value)} aria-label="Couleur" />
      <Switch checked={subject.active} onCheckedChange={(v) => set('active', v)} aria-label="Active" />
      <button type="button" className="rounded-full bg-primary p-2 text-primary-foreground disabled:opacity-50" aria-label="Enregistrer"
        disabled={!subject.label.trim() || save.isPending}
        onClick={() => save.mutate({ subject, isNew: !!isNew }, { ...notify, onSuccess: () => { notify.onSuccess(); onSaved?.(); } })}>
        {isNew ? <Plus className="h-4 w-4" /> : <Save className="h-4 w-4" />}
      </button>
      {!isNew && (
        <button type="button" className="rounded-full p-2 text-destructive" aria-label="Supprimer"
          onClick={() => window.confirm(`Supprimer « ${subject.label} » ?`) && remove.mutate(subject.code, notify)}>
          <Trash2 className="h-4 w-4" />
        </button>
      )}
    </div>
  );
};

export const GradeEditor = ({ grade, subjects, move }: { grade: Grade; subjects: Subject[]; move?: Move }) => {
  const [form, setForm] = useState(grade);
  const [curriculum, setCurriculum] = useState(grade.subjects);
  const saveGrade = useSaveGrade();
  const saveCurriculum = useSaveCurriculum();
  const removeGrade = useDeleteGrade();
  useEffect(() => {
    setForm(grade);
    setCurriculum(grade.subjects);
  }, [grade]);

  const entry = (code: string) => curriculum.find((c) => c.subjectCode === code);
  const toggle = (code: string) =>
    setCurriculum((list) =>
      entry(code) ? list.filter((c) => c.subjectCode !== code) : [...list, { subjectCode: code, sortOrder: 0, defaultSelected: true }],
    );
  const toggleDefault = (code: string) =>
    setCurriculum((list) => list.map((c) => (c.subjectCode === code ? { ...c, defaultSelected: !c.defaultSelected } : c)));
  const ordered = [...subjects].sort((a, b) => a.sortOrder - b.sortOrder);

  return (
    <div className={`${card} space-y-4`}>
      <div className="flex flex-wrap items-center gap-2">
        {move && <MoveButtons move={move} name={grade.code} />}
        <input className={`${input} w-36 font-semibold`} value={form.code} maxLength={20} onChange={(e) => setForm({ ...form, code: e.target.value })}
          aria-label="Classe" title="Nom de la classe affiché aux élèves (ex. 6e, Terminale)" />
        <Switch checked={form.active} onCheckedChange={(v) => setForm({ ...form, active: v })} aria-label="Active" />
        <button type="button" className="rounded-full bg-primary p-2 text-primary-foreground disabled:opacity-50" aria-label="Enregistrer la classe"
          disabled={!form.code.trim() || saveGrade.isPending}
          onClick={() => saveGrade.mutate({ grade: { ...form, code: form.code.trim() }, isNew: false, previousCode: grade.code }, notify)}>
          <Save className="h-4 w-4" />
        </button>
        <button type="button" className="rounded-full p-2 text-destructive" aria-label="Supprimer la classe"
          onClick={() => window.confirm(`Supprimer la classe ${grade.code} ?`) && removeGrade.mutate(grade.code, notify)}>
          <Trash2 className="h-4 w-4" />
        </button>
      </div>

      <div>
        <p className="mb-2 text-sm font-semibold text-foreground">Programme</p>
        <div className="grid gap-1.5 sm:grid-cols-2">
          {ordered.map((s) => {
            const current = entry(s.code);
            return (
              <div key={s.code} className="flex items-center gap-2 rounded-xl bg-muted px-3 py-1.5 text-sm">
                <input type="checkbox" checked={!!current} onChange={() => toggle(s.code)} className="accent-primary" aria-label={`${s.label} au programme`} />
                <span className="flex-1 truncate">{s.label}</span>
                {current && (
                  <label className="flex items-center gap-1 text-xs text-muted-foreground">
                    <input type="checkbox" checked={current.defaultSelected} onChange={() => toggleDefault(s.code)} className="accent-primary" />
                    par défaut
                  </label>
                )}
              </div>
            );
          })}
        </div>
        <button type="button" className="mt-3 rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground"
          onClick={() =>
            saveCurriculum.mutate(
              {
                gradeCode: grade.code,
                subjects: ordered
                  .filter((s) => entry(s.code))
                  .map((s) => ({ subjectCode: s.code, defaultSelected: entry(s.code)!.defaultSelected })),
              },
              notify,
            )
          }>
          Enregistrer le programme
        </button>
      </div>
    </div>
  );
};

export const NewGrade = () => {
  const empty = { code: '' };
  const [form, setForm] = useState(empty);
  const save = useSaveGrade();
  return (
    <div className={`${card} flex flex-wrap items-center gap-2`}>
      <input className={`${input} w-36`} placeholder="Classe (ex. 6e)" maxLength={20} value={form.code}
        onChange={(e) => setForm({ ...form, code: e.target.value })} aria-label="Nouvelle classe" />
      <button type="button" className="flex items-center gap-1 rounded-full bg-primary px-3 py-2 text-sm text-primary-foreground disabled:opacity-50"
        disabled={!form.code.trim() || save.isPending}
        onClick={() => save.mutate({ grade: { ...form, code: form.code.trim() }, isNew: true }, { ...notify, onSuccess: () => { notify.onSuccess(); setForm(empty); } })}>
        <Plus className="h-4 w-4" /> Ajouter la classe
      </button>
    </div>
  );
};

