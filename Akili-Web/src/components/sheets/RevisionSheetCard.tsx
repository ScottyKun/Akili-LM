import { useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import { Loader2, Network, RefreshCw } from 'lucide-react';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError } from '@/lib/api-client';
import { errorMessage } from '@/lib/error-message';
import ComingSoonBadge from '@/components/session/ComingSoonBadge';
import { useGenerateRevisionSheet, useRevisionSheet, useRevisionSheetAvailability } from '@/hooks/api/useRevisionSheets';

const formatDate = (value: string) => new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });

/** Encart « Fiche de révision » du Studio : créer, ouvrir ou refaire la carte mentale du cours. */
const RevisionSheetCard = ({ notebookId }: { notebookId: string }) => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { data: available = true } = useRevisionSheetAvailability();
  const sheet = useRevisionSheet(notebookId);
  const generate = useGenerateRevisionSheet();

  const create = () => {
    if (!available) {
      toast('Les fiches de révision arrivent bientôt.');
      return;
    }
    generate.mutate(notebookId, {
      onSuccess: () => navigate(`/notebook/${notebookId}/fiche`),
      onError: (e) => {
        if (e instanceof ApiError && e.code === 'generation_unavailable') {
          queryClient.invalidateQueries({ queryKey: ['revision-sheet', 'availability'] });
          toast(errorMessage(e));
        } else toast.error(errorMessage(e));
      },
    });
  };

  const current = sheet.data;
  return (
    <section className="rounded-3xl border border-border bg-card p-4 shadow-sm">
      <h3 className="mb-3 flex items-center gap-2 font-semibold text-foreground">
        <Network className="h-4 w-4 text-primary" /> Fiche de révision
      </h3>
      {sheet.isLoading ? (
        <Loader2 className="mx-auto h-5 w-5 animate-spin text-muted-foreground" />
      ) : generate.isPending ? (
        <p className="flex items-center gap-2 rounded-2xl bg-background px-4 py-3 text-sm text-foreground">
          <Loader2 className="h-4 w-4 animate-spin" /> AKILI dessine ta fiche, cela peut prendre une minute…
        </p>
      ) : current ? (
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => navigate(`/notebook/${notebookId}/fiche`)}
            className="min-w-0 flex-1 rounded-2xl border border-border bg-background px-4 py-3 text-left hover:bg-secondary"
          >
            <span className="block truncate text-sm font-semibold text-foreground">{current.title}</span>
            <span className="text-xs text-muted-foreground">Carte mentale · {formatDate(current.createdAt)}</span>
          </button>
          <button
            type="button"
            onClick={create}
            aria-label="Refaire la fiche"
            title="Refaire la fiche"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-secondary text-foreground"
          >
            <RefreshCw className="h-4 w-4" />
          </button>
        </div>
      ) : (
        <button
          type="button"
          onClick={create}
          aria-disabled={!available}
          className={
            available
              ? 'flex w-full items-center justify-center gap-2 rounded-full bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground'
              : 'flex w-full items-center justify-center gap-2 rounded-full bg-secondary px-4 py-2.5 text-sm font-semibold text-muted-foreground'
          }
        >
          <Network className="h-4 w-4" /> Créer ma fiche
          {!available && <ComingSoonBadge />}
        </button>
      )}
    </section>
  );
};

export default RevisionSheetCard;
