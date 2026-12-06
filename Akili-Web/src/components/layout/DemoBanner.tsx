import { isDemoMode } from '@/lib/demo';

/** Bandeau visible en permanence en mode démo, pour ne jamais le confondre avec l'appli réelle. */
const DemoBanner = () => {
  if (!isDemoMode) return null;
  return (
    <div className="bg-brand px-4 py-1.5 text-center text-xs font-medium text-brand-foreground">
      Mode démo — données fictives, aucun compte réel
    </div>
  );
};

export default DemoBanner;
