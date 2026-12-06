import { useState } from 'react';
import { AlertTriangle, CheckCircle2, FileAudio, FileText, Globe, Loader2, MoreHorizontal, Pencil, Plus, RotateCcw, Trash2, Type, Upload } from 'lucide-react';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { ScrollArea } from '@/components/ui/scroll-area';
import AddSourcesDialog from './AddSourcesDialog';
import RenameSourceDialog from './RenameSourceDialog';
import { useSources } from '@/hooks/useSources';
import { useSourceDelete } from '@/hooks/useSourceDelete';
import { useSourceRetry } from '@/hooks/useSourceRetry';
import { canRetry, needsRetry, sourceState, sourceStateLabel, type Source, type SourceState } from '@/lib/source-status';
import { cn } from '@/lib/utils';

interface SourcesPanelProps {
  notebookId?: string;
  onOpenSource: (source: Source) => void;
}

const typeIcon = (type: string) =>
  type === 'website' ? Globe : type === 'audio' || type === 'youtube' ? FileAudio : type === 'text' ? Type : FileText;

const typeLabel: Record<string, string> = {
  pdf: 'PDF',
  text: 'Texte',
  website: 'Site web',
  audio: 'Audio',
  youtube: 'Vidéo',
};

const StateChip = ({ state }: { state: SourceState }) => {
  const Icon =
    state === 'ready' ? CheckCircle2 : state === 'failed' || state === 'empty' ? AlertTriangle : state === 'uploading' ? Upload : Loader2;
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium',
        state === 'ready' && 'bg-[#EEF8F1] text-[#1E8A5A]',
        (state === 'failed' || state === 'empty') && 'bg-destructive/10 text-destructive',
        (state === 'pending' || state === 'uploading' || state === 'processing') && 'bg-secondary text-muted-foreground',
      )}
    >
      <Icon className={cn('h-3 w-3', (state === 'processing' || state === 'pending') && 'animate-spin')} />
      {sourceStateLabel[state]}
    </span>
  );
};

/** Section « Documents » d'un cours : liste, état réel de l'analyse, ouvrir, renommer, relancer, supprimer. */
const SourcesPanel = ({ notebookId, onOpenSource }: SourcesPanelProps) => {
  const { sources, isLoading } = useSources(notebookId);
  const { deleteSource, isDeleting } = useSourceDelete();
  const retry = useSourceRetry(notebookId);
  const [showAdd, setShowAdd] = useState(false);
  const [renaming, setRenaming] = useState<Source | null>(null);
  const [deleting, setDeleting] = useState<Source | null>(null);

  const list = (sources ?? []) as Source[];

  return (
    <ScrollArea className="h-full">
      <div className="mx-auto w-full max-w-3xl p-4 md:p-6">
        <div className="mb-4 flex items-center justify-between gap-3">
          <div>
            <h2 className="text-lg font-semibold text-foreground">Documents</h2>
            <p className="text-xs text-muted-foreground">AKILI s’appuie sur ces documents pour t’expliquer le cours et te faire réviser.</p>
          </div>
          <button
            type="button"
            onClick={() => setShowAdd(true)}
            className="flex shrink-0 items-center gap-1.5 rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground"
          >
            <Plus className="h-4 w-4" /> Ajouter
          </button>
        </div>

        {isLoading ? (
          <p className="py-10 text-center text-sm text-muted-foreground">Chargement des documents…</p>
        ) : list.length === 0 ? (
          <button
            type="button"
            onClick={() => setShowAdd(true)}
            className="flex w-full flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card px-6 py-10 text-center"
          >
            <span className="flex h-12 w-12 items-center justify-center rounded-full bg-secondary">
              <Upload className="h-5 w-5 text-muted-foreground" />
            </span>
            <span className="text-sm font-semibold text-foreground">Ajoute ton premier document</span>
            <span className="text-xs text-muted-foreground">PDF, texte collé, lien vers un site ou fichier audio.</span>
          </button>
        ) : (
          <ul className="space-y-2">
            {list.map((source) => {
              const state = sourceState(source);
              const Icon = typeIcon(source.type);
              const retryable = needsRetry(source) && canRetry(source);
              return (
                <li key={source.id} className="flex items-center gap-3 rounded-2xl border border-border bg-card p-3 shadow-sm">
                  <button type="button" onClick={() => onOpenSource(source)} className="flex min-w-0 flex-1 items-center gap-3 text-left">
                    <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-secondary">
                      <Icon className="h-5 w-5 text-foreground/70" />
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="block truncate text-sm font-medium text-foreground">{source.title}</span>
                      <span className="mt-0.5 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                        {typeLabel[source.type] ?? 'Document'}
                        <StateChip state={state} />
                      </span>
                    </span>
                  </button>
                  {retryable && (
                    <button
                      type="button"
                      onClick={() => retry.mutate(source)}
                      disabled={retry.isPending}
                      className="hidden items-center gap-1 rounded-full bg-secondary px-3 py-1.5 text-xs font-medium text-foreground disabled:opacity-50 sm:flex"
                    >
                      <RotateCcw className="h-3.5 w-3.5" /> Réessayer
                    </button>
                  )}
                  <DropdownMenu>
                    <DropdownMenuTrigger asChild>
                      <button
                        type="button"
                        aria-label={`Actions pour ${source.title}`}
                        className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-muted-foreground hover:bg-secondary"
                      >
                        <MoreHorizontal className="h-4 w-4" />
                      </button>
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end" className="w-52">
                      <DropdownMenuItem onClick={() => onOpenSource(source)}>
                        <FileText className="mr-2 h-4 w-4" /> Ouvrir
                      </DropdownMenuItem>
                      {retryable && (
                        <DropdownMenuItem onClick={() => retry.mutate(source)}>
                          <RotateCcw className="mr-2 h-4 w-4" /> Relancer l’analyse
                        </DropdownMenuItem>
                      )}
                      <DropdownMenuItem onClick={() => setRenaming(source)}>
                        <Pencil className="mr-2 h-4 w-4" /> Renommer
                      </DropdownMenuItem>
                      <DropdownMenuSeparator />
                      <DropdownMenuItem onClick={() => setDeleting(source)} className="text-destructive focus:text-destructive">
                        <Trash2 className="mr-2 h-4 w-4" /> Supprimer
                      </DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      <AddSourcesDialog open={showAdd} onOpenChange={setShowAdd} notebookId={notebookId} />
      <RenameSourceDialog
        open={!!renaming}
        onOpenChange={(open) => !open && setRenaming(null)}
        source={renaming}
        notebookId={notebookId}
      />
      <AlertDialog open={!!deleting} onOpenChange={(open) => !open && setDeleting(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer « {deleting?.title} » ?</AlertDialogTitle>
            <AlertDialogDescription>
              Le document sera supprimé définitivement. Les séances et quiz déjà créés restent disponibles.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction
              disabled={isDeleting}
              onClick={() => {
                if (deleting) deleteSource(deleting.id);
                setDeleting(null);
              }}
              className="bg-destructive hover:bg-destructive/90"
            >
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </ScrollArea>
  );
};

export default SourcesPanel;
