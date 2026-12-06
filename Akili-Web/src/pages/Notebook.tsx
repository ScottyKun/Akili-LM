import { useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { FileText, GraduationCap, MessageCircle, type LucideIcon } from 'lucide-react';
import { useNotebooks } from '@/hooks/useNotebooks';
import { useSources } from '@/hooks/useSources';
import NotebookHeader from '@/components/notebook/NotebookHeader';
import ChatArea from '@/components/notebook/ChatArea';
import SourcesPanel from '@/components/notebook/SourcesPanel';
import StudioSidebar from '@/components/notebook/StudioSidebar';
import SourceViewerSheet from '@/components/notebook/SourceViewerSheet';
import type { Source } from '@/lib/source-status';
import type { Citation } from '@/types/message';
import { cn } from '@/lib/utils';

type Section = 'chat' | 'documents' | 'studio';

const sections: { id: Section; label: string; hint: string; icon: LucideIcon }[] = [
  { id: 'chat', label: 'Discussion', hint: 'Pose tes questions', icon: MessageCircle },
  { id: 'documents', label: 'Documents', hint: 'Tes supports de cours', icon: FileText },
  { id: 'studio', label: 'Réviser', hint: 'Fiche, séances, quiz, notes', icon: GraduationCap },
];

const isSection = (value: string | null): value is Section => sections.some((s) => s.id === value);

/**
 * Un cours : une section à la fois (Discussion, Documents, Réviser), choisie dans la barre latérale (ordinateur)
 * ou les onglets (mobile). Le lecteur de document s'ouvre en panneau par-dessus, depuis une citation ou la liste.
 * La section est dans l'URL (?section=…) pour qu'un lien ou le bouton retour y ramène.
 */
const Notebook = () => {
  const { id: notebookId } = useParams();
  const [params, setParams] = useSearchParams();
  const section: Section = isSection(params.get('section')) ? (params.get('section') as Section) : 'chat';
  const { notebooks } = useNotebooks();
  const { sources } = useSources(notebookId);
  const [citation, setCitation] = useState<Citation | null>(null);

  const notebook = notebooks?.find((n) => n.id === notebookId);
  const documentCount = sources?.length ?? 0;

  const go = (next: Section) => {
    const updated = new URLSearchParams(params);
    if (next === 'chat') updated.delete('section');
    else updated.set('section', next);
    setParams(updated, { replace: true });
  };

  const openSource = (source: Source) =>
    setCitation({
      citation_id: -1, // ouverture depuis la liste : pas de passage à surligner
      source_id: source.id,
      source_title: source.title,
      source_type: source.type,
      chunk_index: 0,
      excerpt: 'Document complet',
    });

  return (
    <div className="flex h-[100dvh] flex-col overflow-hidden bg-background">
      <NotebookHeader title={notebook?.title || 'Cours sans titre'} notebookId={notebookId} subjectCode={notebook?.subject_code} />

      <nav className="flex gap-1 border-b border-border bg-card px-2 py-2 md:hidden" aria-label="Sections du cours">
        {sections.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            onClick={() => go(id)}
            aria-current={section === id ? 'page' : undefined}
            className={cn(
              'flex flex-1 items-center justify-center gap-1.5 rounded-full px-2 py-2 text-xs font-semibold transition-colors',
              section === id ? 'bg-primary text-primary-foreground' : 'text-foreground/60',
            )}
          >
            <Icon className="h-4 w-4" />
            {label}
            {id === 'documents' && documentCount > 0 && <span className="opacity-70">{documentCount}</span>}
          </button>
        ))}
      </nav>

      <div className="flex flex-1 overflow-hidden">
        {/* Barre latérale ordinateur */}
        <aside className="hidden w-60 shrink-0 flex-col gap-1 border-r border-border bg-card p-3 md:flex" aria-label="Sections du cours">
          {sections.map(({ id, label, hint, icon: Icon }) => (
            <button
              key={id}
              type="button"
              onClick={() => go(id)}
              aria-current={section === id ? 'page' : undefined}
              className={cn(
                'flex items-center gap-3 rounded-2xl px-3 py-2.5 text-left transition-colors',
                section === id ? 'bg-primary text-primary-foreground' : 'text-foreground hover:bg-secondary',
              )}
            >
              <Icon className="h-5 w-5 shrink-0" />
              <span className="min-w-0 flex-1">
                <span className="block text-sm font-semibold">{label}</span>
                <span className={cn('block truncate text-xs', section === id ? 'text-primary-foreground/75' : 'text-muted-foreground')}>
                  {id === 'documents' ? `${documentCount} document${documentCount > 1 ? 's' : ''}` : hint}
                </span>
              </span>
            </button>
          ))}
        </aside>

        <main className="min-w-0 flex-1 overflow-hidden">
          {section === 'chat' && (
            <ChatArea notebookId={notebookId} notebook={notebook} onCitationClick={setCitation} onOpenDocuments={() => go('documents')} />
          )}
          {section === 'documents' && <SourcesPanel notebookId={notebookId} onOpenSource={openSource} />}
          {section === 'studio' && <StudioSidebar notebookId={notebookId} onCitationClick={setCitation} />}
        </main>
      </div>

      <SourceViewerSheet notebookId={notebookId} citation={citation} onClose={() => setCitation(null)} />
    </div>
  );
};

export default Notebook;
