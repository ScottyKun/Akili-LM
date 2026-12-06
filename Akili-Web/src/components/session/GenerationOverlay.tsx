import AkiliOrb from './AkiliOrb';

/** Plein écran pendant la génération (le modèle peut mettre jusqu'à une minute). */
const GenerationOverlay = ({ label = 'AKILI prépare ta séance…' }: { label?: string }) => (
  <div className="fixed inset-0 z-50 flex flex-col items-center justify-center gap-4 bg-background/90 backdrop-blur-sm">
    <AkiliOrb glow="#2F7BE5" className="h-40 w-40" />
    <p className="text-base font-semibold text-foreground">{label}</p>
    <p className="max-w-xs text-center text-sm text-muted-foreground">
      Je relis ton cours pour te poser les bonnes questions. Ça peut prendre jusqu’à une minute.
    </p>
  </div>
);

export default GenerationOverlay;
