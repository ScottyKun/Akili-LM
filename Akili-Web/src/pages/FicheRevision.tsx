import { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { ArrowLeft, Download, Loader2, RefreshCw } from 'lucide-react';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import MindCardView from '@/components/blocks/MindCardView';
import { parseMindCard } from '@/components/blocks/types';
import { useNotebooks } from '@/hooks/useNotebooks';
import { useCatalog } from '@/hooks/api/useCatalog';
import { useGenerateRevisionSheet, useRevisionSheet } from '@/hooks/api/useRevisionSheets';
import { errorMessage } from '@/lib/error-message';
import { exportElementToPdf, pdfFileName } from '@/lib/export-pdf';
import { ReadingSettingsOverride, useReadingSettings } from '@/contexts/ReadingPreferencesContext';

/** Largeur de la fiche exportée : mise en page « grand écran » quelle que soit la taille de l'écran de l'élève. */
const EXPORT_WIDTH = 1280;

/**
 * Fiche de révision d'un cours, en carte mentale. « Télécharger » produit un PDF A4 paysage : la fiche est rendue
 * hors écran en mise en page large, sans les boutons d'aide (écoute, mot à mot, étape suivante), puis photographiée.
 */
const FicheRevision = () => {
  const { notebookId } = useParams();
  const navigate = useNavigate();
  const sheet = useRevisionSheet(notebookId);
  const generate = useGenerateRevisionSheet();
  const { notebooks } = useNotebooks();
  const { data: catalog } = useCatalog();

  const notebook = notebooks?.find((n) => n.id === notebookId);
  const subject = catalog?.subjects.find((s) => s.code === notebook?.subject_code) ?? null;
  const card = useMemo(() => parseMindCard(sheet.data?.sheet), [sheet.data]);
  const back = () => navigate(`/notebook/${notebookId}?section=studio`);

  const settings = useReadingSettings();
  const exportSettings = useMemo(
    () => ({ ...settings, wordByWord: false, textToSpeech: false, oneBlockAtATime: false, lineHighlight: false }),
    [settings],
  );
  const exportRef = useRef<HTMLDivElement>(null);
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    if (!exporting || !card) return;
    let cancelled = false;
    const run = async () => {
      // Laisse le navigateur dessiner la fiche hors écran (polices, formules) avant la capture.
      await new Promise((resolve) => setTimeout(resolve, 300));
      if (cancelled || !exportRef.current) return;
      try {
        await exportElementToPdf(exportRef.current, pdfFileName(card.title));
      } catch (e) {
        console.error('PDF export failed', e);
        toast.error('Le téléchargement de la fiche a échoué. Réessaie dans un instant.');
      } finally {
        if (!cancelled) setExporting(false);
      }
    };
    run();
    return () => {
      cancelled = true;
    };
  }, [exporting, card]);

  const redo = () =>
    notebookId && generate.mutate(notebookId, { onError: (e) => toast.error(errorMessage(e)) });

  return (
    <div className="min-h-[100dvh] bg-background">
      <header className="no-print sticky top-0 z-10 flex items-center gap-3 border-b border-border bg-card/90 px-4 py-3 backdrop-blur md:px-6">
        <button type="button" onClick={back} aria-label="Retour au cours" className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-background">
          <ArrowLeft className="h-4 w-4" />
        </button>
        <p className="min-w-0 flex-1 truncate font-semibold text-foreground">Fiche de révision{notebook?.title ? ` · ${notebook.title}` : ''}</p>
        {card && (
          <button
            type="button"
            onClick={() => setExporting(true)}
            disabled={exporting}
            className="flex items-center gap-1.5 rounded-full bg-secondary px-3 py-1.5 text-sm font-medium text-foreground disabled:opacity-60"
          >
            {exporting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Download className="h-4 w-4" />}
            <span className="hidden sm:inline">Télécharger</span>
          </button>
        )}
        <button
          type="button"
          onClick={redo}
          disabled={generate.isPending}
          className="flex items-center gap-1.5 rounded-full bg-secondary px-3 py-1.5 text-sm font-medium text-foreground disabled:opacity-60"
        >
          {generate.isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : <RefreshCw className="h-4 w-4" />}
          {sheet.data ? 'Refaire' : 'Créer'}
        </button>
      </header>

      <main className="mx-auto w-full max-w-7xl p-3 md:p-6">
        {generate.isPending ? (
          <p className="flex items-center justify-center gap-2 py-16 text-foreground">
            <Loader2 className="h-5 w-5 animate-spin" /> AKILI dessine ta fiche, cela peut prendre une minute…
          </p>
        ) : sheet.isLoading ? (
          <LoadingBlock />
        ) : sheet.error ? (
          <ErrorBlock error={sheet.error} onRetry={() => sheet.refetch()} />
        ) : !sheet.data ? (
          <p className="py-16 text-center text-muted-foreground">Tu n’as pas encore de fiche pour ce cours. Clique sur « Créer ».</p>
        ) : !card ? (
          <p className="py-16 text-center text-muted-foreground">Cette fiche ne peut pas s’afficher. Clique sur « Refaire ».</p>
        ) : (
          <MindCardView card={card} subject={subject} />
        )}
      </main>

      {exporting && card && (
        <div aria-hidden className="pointer-events-none fixed left-[-20000px] top-0" style={{ width: EXPORT_WIDTH }}>
          <ReadingSettingsOverride value={exportSettings}>
            <div ref={exportRef} className="bg-background p-4">
              <MindCardView card={card} subject={subject} wide />
            </div>
          </ReadingSettingsOverride>
        </div>
      )}
    </div>
  );
};

export default FicheRevision;
