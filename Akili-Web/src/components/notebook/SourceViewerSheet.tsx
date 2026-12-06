import { AlertTriangle, Loader2, RotateCcw } from 'lucide-react';
import { Sheet, SheetContent, SheetDescription, SheetTitle } from '@/components/ui/sheet';
import SourceContentViewer from '@/components/chat/SourceContentViewer';
import { useSources } from '@/hooks/useSources';
import { useSourceRetry } from '@/hooks/useSourceRetry';
import { canRetry, needsRetry, sourceState, type Source } from '@/lib/source-status';
import type { Citation } from '@/types/message';

interface SourceViewerSheetProps {
  notebookId?: string;
  citation: Citation | null;
  onClose: () => void;
}

/**
 * Lecteur de document, en panneau latéral (plein écran sur mobile) : guide du document (résumé n8n), texte extrait,
 * passage surligné quand on arrive depuis une citation de la discussion.
 */
const SourceViewerSheet = ({ notebookId, citation, onClose }: SourceViewerSheetProps) => {
  const { sources } = useSources(notebookId);
  const retry = useSourceRetry(notebookId);
  const source = (sources as Source[] | undefined)?.find((s) => s.id === citation?.source_id);
  const state = source ? sourceState(source) : null;

  return (
    <Sheet open={!!citation} onOpenChange={(open) => !open && onClose()}>
      <SheetContent side="right" className="flex w-full flex-col gap-0 bg-background p-0 sm:max-w-xl">
        <SheetTitle className="sr-only">{citation?.source_title ?? 'Document'}</SheetTitle>
        <SheetDescription className="sr-only">Contenu du document</SheetDescription>
        {citation && source && state === 'ready' ? (
          <SourceContentViewer
            citation={citation}
            sourceContent={source.content ?? ''}
            sourceSummary={source.summary ?? ''}
            sourceUrl={source.url ?? ''}
            className="flex-1 overflow-hidden"
            isOpenedFromSourceList={citation.citation_id === -1}
          />
        ) : (
          <div className="flex flex-1 flex-col items-center justify-center gap-3 px-8 text-center">
            {state === 'processing' || state === 'uploading' || state === 'pending' ? (
              <>
                <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
                <p className="text-sm font-medium text-foreground">AKILI analyse ce document…</p>
                <p className="text-xs text-muted-foreground">Le texte apparaîtra ici dès que l’analyse sera terminée.</p>
              </>
            ) : (
              <>
                <AlertTriangle className="h-6 w-6 text-destructive" />
                <p className="text-sm font-medium text-foreground">{citation?.source_title}</p>
                <p className="text-xs text-muted-foreground">
                  {source
                    ? 'Le texte de ce document n’a pas pu être extrait. Sans texte, AKILI ne peut pas s’en servir.'
                    : 'Ce document n’existe plus.'}
                </p>
                {source && needsRetry(source) && canRetry(source) && (
                  <button
                    type="button"
                    onClick={() => retry.mutate(source)}
                    disabled={retry.isPending}
                    className="mt-1 flex items-center gap-2 rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
                  >
                    <RotateCcw className="h-4 w-4" /> Relancer l’analyse
                  </button>
                )}
              </>
            )}
          </div>
        )}
      </SheetContent>
    </Sheet>
  );
};

export default SourceViewerSheet;
