import { Loader2, WifiOff } from 'lucide-react';
import { errorMessage } from '@/lib/error-message';

/** Affichage commun du chargement et des erreurs d'appel au backend. */
export const LoadingBlock = ({ label = 'Chargement…' }: { label?: string }) => (
  <div className="flex flex-col items-center gap-3 py-12 text-sm text-muted-foreground">
    <Loader2 className="h-6 w-6 animate-spin" />
    {label}
  </div>
);

export const ErrorBlock = ({ error, onRetry }: { error: unknown; onRetry?: () => void }) => (
  <div className="flex flex-col items-center gap-3 rounded-3xl border border-border bg-card px-6 py-10 text-center">
    <WifiOff className="h-6 w-6 text-muted-foreground" />
    <p className="text-sm text-foreground">{errorMessage(error)}</p>
    {onRetry && (
      <button type="button" onClick={onRetry} className="rounded-full bg-primary px-5 py-2 text-sm font-semibold text-primary-foreground">
        Réessayer
      </button>
    )}
  </div>
);
