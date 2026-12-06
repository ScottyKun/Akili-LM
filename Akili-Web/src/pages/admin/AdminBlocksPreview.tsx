import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { Switch } from '@/components/ui/switch';
import MindCardView from '@/components/blocks/MindCardView';
import { sampleCard } from '@/components/blocks/sample-card';
import { parseMindCard } from '@/components/blocks/types';
import { useCatalog } from '@/hooks/api/useCatalog';
import { ReadingSettingsOverride } from '@/contexts/ReadingPreferencesContext';
import { defaultReadingSettings, valueLabels, type ReadingSettings } from '@/lib/reading';
import { card, input } from '@/components/admin/admin-ui';

type BoolKey = {
  [K in keyof ReadingSettings]: ReadingSettings[K] extends boolean ? K : never;
}[keyof ReadingSettings];

const toggles: { key: BoolKey; label: string }[] = [
  { key: 'numberColorCode', label: 'Couleurs des chiffres' },
  { key: 'keyTermsHighlight', label: 'Mots importants surlignés' },
  { key: 'wordByWord', label: 'Lecture mot à mot' },
  { key: 'textToSpeech', label: 'Lecture à voix haute' },
  { key: 'lineHighlight', label: 'Règle de lecture' },
  { key: 'oneBlockAtATime', label: 'Un bloc à la fois' },
];

/** Préréglage proche d'un élève avec troubles de la lecture et du calcul (valeurs du catalogue). */
const preset: ReadingSettings = {
  ...defaultReadingSettings,
  fontFamily: 'andika',
  fontScale: 115,
  lineHeight: 'large',
  letterSpacing: 'large',
  wordByWord: true,
  lineHighlight: true,
  keyTermsHighlight: true,
  textToSpeech: true,
  numberColorCode: true,
  quizTimer: false,
};

/**
 * Aperçu d'une fiche de révision (carte mentale) avec chaque réglage de lecture : fiche fictive, ou JSON collé
 * (sortie d'un test du skill dans un outil en ligne, ou du workflow n8n). Les réglages ne s'appliquent qu'à l'aperçu.
 */
const AdminBlocksPreview = () => {
  const [settings, setSettings] = useState<ReadingSettings>(preset);
  const { data: catalog } = useCatalog();
  // La fiche fictive porte sur les fractions : couleur et nom de la matière viennent du catalogue.
  const subject = catalog?.subjects.find((s) => s.code === 'mathematiques') ?? null;
  const [json, setJson] = useState('');
  const pasted = useMemo(() => {
    if (!json.trim()) return { card: null, error: null };
    try {
      const card = parseMindCard(JSON.parse(json));
      return card ? { card, error: null } : { card: null, error: 'JSON lu, mais ce n’est pas une fiche : il faut au moins title et une branche valide.' };
    } catch {
      return { card: null, error: 'Ce texte n’est pas un JSON valide.' };
    }
  }, [json]);
  const set = <K extends keyof ReadingSettings>(key: K, value: ReadingSettings[K]) => setSettings((s) => ({ ...s, [key]: value }));

  return (
    <AdminShell>
      <div className="mb-4 flex items-center gap-3">
        <Link to="/admin/reglages" aria-label="Retour aux réglages" className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm">
          <ArrowLeft className="h-4 w-4" />
        </Link>
        <h1 className="text-xl font-semibold text-foreground">Aperçu d’une fiche</h1>
      </div>

      <section className={`${card} mb-4 space-y-3`}>
        <div className="flex flex-wrap items-center gap-2">
          <button type="button" onClick={() => setSettings(defaultReadingSettings)} className="rounded-full border border-border px-3 py-1.5 text-xs">
            Sans réglage
          </button>
          <button type="button" onClick={() => setSettings(preset)} className="rounded-full border border-border px-3 py-1.5 text-xs">
            Lecture + calcul
          </button>
        </div>
        <div className="grid gap-2 sm:grid-cols-2">
          {toggles.map((t) => (
            <label key={t.key} className="flex items-center justify-between gap-2 text-sm text-foreground">
              {t.label}
              <Switch checked={settings[t.key]} onCheckedChange={(v) => set(t.key, v)} />
            </label>
          ))}
        </div>
        <div className="flex flex-wrap gap-2 text-sm">
          <select value={settings.fontFamily} onChange={(e) => set('fontFamily', e.target.value as ReadingSettings['fontFamily'])} className={input} aria-label="Police">
            {(['system', 'lexend', 'andika', 'opendyslexic'] as const).map((v) => <option key={v} value={v}>{valueLabels[v]}</option>)}
          </select>
          <select value={settings.lineHeight} onChange={(e) => set('lineHeight', e.target.value as ReadingSettings['lineHeight'])} className={input} aria-label="Interligne">
            {(['normal', 'large', 'very_large'] as const).map((v) => <option key={v} value={v}>Interligne {valueLabels[v].toLowerCase()}</option>)}
          </select>
          <select value={settings.letterSpacing} onChange={(e) => set('letterSpacing', e.target.value as ReadingSettings['letterSpacing'])} className={input} aria-label="Espacement">
            {(['normal', 'large', 'very_large'] as const).map((v) => <option key={v} value={v}>Espacement {valueLabels[v].toLowerCase()}</option>)}
          </select>
        </div>
      </section>

      <section className={`${card} mb-4 space-y-2`}>
        <label htmlFor="pasted-json" className="text-sm font-semibold text-foreground">Coller un JSON de fiche (facultatif)</label>
        <textarea
          id="pasted-json"
          value={json}
          onChange={(e) => setJson(e.target.value)}
          rows={4}
          placeholder='{"title": "…", "anchor": {…}, "branches": [ … ]}'
          className={`${input} w-full font-mono text-xs`}
        />
        <p className="text-xs text-muted-foreground">
          {pasted.error ?? (pasted.card ? 'Fiche collée affichée ci-dessous.' : 'Sans JSON, la fiche fictive est affichée. La fiche seule ou la réponse complète du workflow ({ sheet: … }) sont acceptées.')}
        </p>
      </section>

      <ReadingSettingsOverride value={settings}>
        <div style={{ fontSize: `${settings.fontScale}%` }}>
          <MindCardView key={JSON.stringify(settings)} card={pasted.card ?? sampleCard} subject={subject} />
        </div>
      </ReadingSettingsOverride>
    </AdminShell>
  );
};

export default AdminBlocksPreview;
