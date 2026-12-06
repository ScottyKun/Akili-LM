import { createContext, useContext, useEffect, type ReactNode } from 'react';
import { useAuth } from '@/contexts/AuthContext';
import { useProfile } from '@/hooks/api/useProfile';
import { useReadingPreferences } from '@/hooks/api/useReadingPreferences';
import { isAdminUser } from '@/lib/roles';
import {
  defaultReadingSettings,
  fontStacks,
  letterSpacings,
  lineHeights,
  toReadingSettings,
  type ReadingSettings,
} from '@/lib/reading';

const ReadingSettingsContext = createContext<ReadingSettings>(defaultReadingSettings);

/** Réglages de lecture en vigueur (valeurs par défaut hors espace élève). */
export const useReadingSettings = () => useContext(ReadingSettingsContext);

/**
 * Remplace les réglages pour une partie de la page (aperçu dans l'administration). N'applique rien à la page entière :
 * les composants de blocs posent eux-mêmes police et interligne sur leur conteneur.
 */
export const ReadingSettingsOverride = ({ value, children }: { value: ReadingSettings; children: ReactNode }) => (
  <ReadingSettingsContext.Provider value={value}>{children}</ReadingSettingsContext.Provider>
);

/** Pose les réglages sur <html> : police, taille, espacements valent pour tout l'espace élève. */
const applyToDocument = (s: ReadingSettings | null) => {
  const root = document.documentElement;
  const font = s ? fontStacks[s.fontFamily] : null;
  const lh = s ? lineHeights[s.lineHeight] : null;
  const spacing = s ? letterSpacings[s.letterSpacing] : null;
  const scaled = !!s && s.fontScale !== 100;

  if (font || lh || spacing || scaled) root.setAttribute('data-reading', '');
  else root.removeAttribute('data-reading');

  root.style.setProperty('--reading-scale', s ? String(s.fontScale / 100) : '1');
  if (font) root.style.setProperty('--reading-font', font);
  else root.style.removeProperty('--reading-font');
  if (lh) {
    root.setAttribute('data-reading-lh', '');
    root.style.setProperty('--reading-line-height', String(lh));
  } else {
    root.removeAttribute('data-reading-lh');
    root.style.removeProperty('--reading-line-height');
  }
  root.style.setProperty('--reading-letter-spacing', spacing?.letter ?? 'normal');
  root.style.setProperty('--reading-word-spacing', spacing?.word ?? 'normal');
};

/**
 * Charge les réglages de lecture de l'élève connecté et les applique à toute la page.
 * Rien n'est chargé pour un gestionnaire ou un enseignant.
 */
export const ReadingPreferencesProvider = ({ children }: { children: ReactNode }) => {
  const { user, isAuthenticated } = useAuth();
  const admin = isAdminUser(user);
  const { data: profile } = useProfile();
  const student = isAuthenticated && !admin && !!profile && (profile.roles ?? ['student']).includes('student');
  const { data } = useReadingPreferences(student);
  const settings = student && data ? toReadingSettings(data.values) : defaultReadingSettings;

  useEffect(() => {
    applyToDocument(student && data ? settings : null);
    // settings est dérivé de data : pas besoin de le suivre séparément
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [student, data]);

  return <ReadingSettingsContext.Provider value={settings}>{children}</ReadingSettingsContext.Provider>;
};
