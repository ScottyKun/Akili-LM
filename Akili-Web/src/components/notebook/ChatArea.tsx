import { useEffect, useMemo, useRef, useState } from 'react';
import { AlertTriangle, ChevronDown, FileText, Loader2, Paperclip, RotateCcw, Send, Sparkles, Upload } from 'lucide-react';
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
import AkiliOrb from '@/components/session/AkiliOrb';
import { akiliPhases } from '@/components/session/akili-phases';
import MarkdownRenderer from '@/components/chat/MarkdownRenderer';
import { useChatMessages } from '@/hooks/useChatMessages';
import { useSources } from '@/hooks/useSources';
import { hasUsableSource, sourceState, type Source } from '@/lib/source-status';
import { cn } from '@/lib/utils';
import type { Citation, EnhancedChatMessage } from '@/types/message';
import SaveToNoteButton from './SaveToNoteButton';
import { ContentBlocks } from '@/components/blocks/ContentBlocks';
import { parseSummaryBlocks } from '@/components/blocks/types';
import AddSourcesDialog from './AddSourcesDialog';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';

interface ChatAreaProps {
  notebookId?: string;
  notebook?: {
    id: string;
    title: string;
    description?: string | null;
    /** Résumé en blocs (étapes, définitions…), quand le workflow l'a produit. */
    summary_blocks?: unknown;
    generation_status?: string | null;
    example_questions?: string[] | null;
  } | null;
  onCitationClick?: (citation: Citation) => void;
  /** Ouvre la section Documents (pour relancer une analyse). */
  onOpenDocuments?: () => void;
}

/** Suggestions quand le résumé du cours n'en propose pas (formulations génériques, valables pour tout cours). */
const FALLBACK_SUGGESTIONS = ['Résume ce cours', 'Explique-moi la notion la plus importante', 'Pose-moi une question pour vérifier'];

/** Délai au-delà duquel on considère que la réponse n'arrivera pas (le workflow répond via Realtime). */
const ANSWER_TIMEOUT_MS = 120_000;

const isUserMessage = (msg: EnhancedChatMessage) => {
  const type = msg.message?.type;
  return type === 'human';
};

/**
 * Discussion avec AKILI sur les documents du cours. Même langage visuel que la séance de révision :
 * orbe et pastille d'état, bulles arrondies, barre de saisie en pilule.
 */
const ChatArea = ({ notebookId, notebook, onCitationClick, onOpenDocuments }: ChatAreaProps) => {
  const [message, setMessage] = useState('');
  const [pending, setPending] = useState<string | null>(null);
  const [waiting, setWaiting] = useState(false);
  const [failedText, setFailedText] = useState<string | null>(null);
  const [usedSuggestions, setUsedSuggestions] = useState<Set<string>>(new Set());
  const [showAdd, setShowAdd] = useState(false);
  const [confirmReset, setConfirmReset] = useState(false);
  const [summaryOpen, setSummaryOpen] = useState(false);
  const [summaryPanel, setSummaryPanel] = useState(false);
  const bottomRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLTextAreaElement>(null);
  const lastCount = useRef(0);

  const { messages, sendMessage, isSending, deleteChatHistory, isDeletingChatHistory } = useChatMessages(notebookId);
  const { sources } = useSources(notebookId);
  const list = (sources ?? []) as Source[];
  const ready = hasUsableSource(list);
  const analysing = list.some((s) => ['pending', 'uploading', 'processing'].includes(sourceState(s)));
  const generatingSummary = notebook?.generation_status === 'generating';
  const summary = useMemo(() => parseSummaryBlocks(notebook?.summary_blocks), [notebook?.summary_blocks]);
  const busy = isSending || !!pending || waiting;
  const phase = akiliPhases[busy || generatingSummary ? 'thinking' : 'listening'];
  const hasConversation = messages.length > 0 || !!pending || waiting || !!failedText;

  // Une nouvelle réponse est arrivée par Realtime : fin de l'attente.
  useEffect(() => {
    if (messages.length > lastCount.current) {
      setPending(null);
      setWaiting(false);
    }
    lastCount.current = messages.length;
  }, [messages.length]);

  useEffect(() => {
    if (!waiting) return;
    const timer = setTimeout(() => {
      setWaiting(false);
      setFailedText('timeout');
    }, ANSWER_TIMEOUT_MS);
    return () => clearTimeout(timer);
  }, [waiting]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages.length, pending, waiting, failedText]);

  const send = async (text?: string) => {
    const content = (text ?? message).trim();
    if (!content || !notebookId || !ready || busy) return;
    setFailedText(null);
    setPending(content);
    setMessage('');
    try {
      await sendMessage({ notebookId, role: 'user', content });
      setWaiting(true);
    } catch (error) {
      console.error('Failed to send message:', error);
      setPending(null);
      setFailedText(content);
    }
  };

  const suggestions = (notebook?.example_questions?.length ? notebook.example_questions : FALLBACK_SUGGESTIONS).filter(
    (q) => !usedSuggestions.has(q),
  );
  const pickSuggestion = (q: string) => {
    setUsedSuggestions((prev) => new Set(prev).add(q));
    send(q);
  };

  const placeholder = !list.length
    ? 'Ajoute un document pour commencer…'
    : !ready
      ? analysing
        ? 'AKILI analyse tes documents…'
        : 'Aucun document n’a pu être analysé'
      : 'Pose ta question sur le cours…';

  const statusPill = (
    <span className="inline-flex items-center gap-2 rounded-full bg-card px-3 py-1 text-xs font-medium text-foreground shadow-sm">
      <span className="h-2 w-2 rounded-full" style={{ backgroundColor: phase.color }} />
      {phase.label}
    </span>
  );

  const suggestionChips = ready && !busy && suggestions.length > 0 && (
    <div className={cn('flex gap-2', hasConversation ? 'overflow-x-auto pb-1' : 'flex-wrap justify-center')}>
      {suggestions.map((q) => (
        <button
          key={q}
          type="button"
          onClick={() => pickSuggestion(q)}
          className="flex shrink-0 items-center gap-1.5 rounded-full border border-border bg-card px-3.5 py-2 text-left text-xs font-medium text-foreground shadow-sm hover:bg-secondary"
        >
          <Sparkles className="h-3.5 w-3.5 shrink-0 text-brand" />
          {q}
        </button>
      ))}
    </div>
  );

  return (
    <div className="flex h-full flex-col overflow-hidden">
      {hasConversation && (
        <div className="flex items-center gap-3 border-b border-border bg-card/70 px-4 py-2.5 backdrop-blur">
          <AkiliOrb glow={phase.color} className="h-8 w-8 shrink-0" />
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-foreground">{notebook?.title || 'Cours sans titre'}</p>
            <p className="text-xs text-muted-foreground">{phase.label}</p>
          </div>
          {(summary || notebook?.description) && (
            <button
              type="button"
              onClick={() => setSummaryPanel(true)}
              className="flex items-center gap-1.5 rounded-full bg-secondary px-3 py-1.5 text-xs font-medium text-foreground"
            >
              <FileText className="h-3.5 w-3.5" />
              Résumé
            </button>
          )}
          <button
            type="button"
            onClick={() => setConfirmReset(true)}
            disabled={isDeletingChatHistory || busy}
            className="flex items-center gap-1.5 rounded-full bg-secondary px-3 py-1.5 text-xs font-medium text-foreground disabled:opacity-50"
          >
            <RotateCcw className={cn('h-3.5 w-3.5', isDeletingChatHistory && 'animate-spin')} />
            Nouvelle discussion
          </button>
        </div>
      )}

      <div className="flex-1 overflow-y-auto">
        <div className="mx-auto w-full max-w-3xl px-4 py-6">
          {!hasConversation ? (
            <div className={cn('rounded-3xl bg-gradient-to-b px-5 pb-6 pt-5 transition-colors duration-500', phase.background)}>
              <div className="flex justify-center">{statusPill}</div>
              <div className="flex justify-center py-4">
                <AkiliOrb glow={phase.color} className="h-28 w-28 md:h-36 md:w-36" />
              </div>
              <h1 className="text-center text-2xl font-semibold text-foreground">{notebook?.title || 'Cours sans titre'}</h1>
              <p className="mt-1 text-center text-sm text-muted-foreground">
                {list.length === 0
                  ? 'Ajoute ton cours et pose-moi toutes tes questions dessus.'
                  : `Pose tes questions sur ce cours · ${list.length} document${list.length > 1 ? 's' : ''}`}
              </p>

              {list.length === 0 ? (
                <div className="mt-5 flex justify-center">
                  <button
                    type="button"
                    onClick={() => setShowAdd(true)}
                    className="flex items-center gap-2 rounded-full bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground"
                  >
                    <Upload className="h-4 w-4" /> Ajouter un document
                  </button>
                </div>
              ) : !ready ? (
                <div className="mx-auto mt-5 max-w-md rounded-2xl bg-card px-4 py-3 text-center text-sm shadow-sm">
                  {analysing ? (
                    <p className="flex items-center justify-center gap-2 text-foreground">
                      <Loader2 className="h-4 w-4 animate-spin" /> AKILI lit tes documents, encore un instant…
                    </p>
                  ) : (
                    <>
                      <p className="text-foreground">Aucun document n’a pu être analysé pour l’instant.</p>
                      {onOpenDocuments && (
                        <button type="button" onClick={onOpenDocuments} className="mt-2 text-sm font-semibold text-primary underline">
                          Voir mes documents
                        </button>
                      )}
                    </>
                  )}
                </div>
              ) : null}

              {(generatingSummary || notebook?.description || summary) && (
                <div className="mx-auto mt-5 max-w-xl rounded-2xl bg-card p-4 shadow-sm">
                  <p className="mb-1.5 flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    <FileText className="h-3.5 w-3.5" /> Résumé du cours
                  </p>
                  {generatingSummary ? (
                    <p className="flex items-center gap-2 text-sm text-muted-foreground">
                      <Loader2 className="h-4 w-4 animate-spin" /> AKILI prépare le résumé…
                    </p>
                  ) : (
                    <>
                      <div className={cn('relative overflow-hidden', !summaryOpen && 'max-h-24')}>
                        {summary ? (
                          <ContentBlocks blocks={summary.blocks} keyTerms={summary.keyTerms} />
                        ) : (
                          <MarkdownRenderer content={notebook?.description ?? ''} className="prose prose-sm max-w-none text-foreground" />
                        )}
                        {!summaryOpen && <div className="absolute inset-x-0 bottom-0 h-8 bg-gradient-to-t from-card to-transparent" />}
                      </div>
                      <button
                        type="button"
                        onClick={() => setSummaryOpen((v) => !v)}
                        className="mt-1 flex items-center gap-1 text-xs font-semibold text-primary"
                      >
                        {summaryOpen ? 'Réduire' : 'Lire la suite'}
                        <ChevronDown className={cn('h-3.5 w-3.5 transition-transform', summaryOpen && 'rotate-180')} />
                      </button>
                    </>
                  )}
                </div>
              )}

              {suggestionChips && <div className="mt-5">{suggestionChips}</div>}
            </div>
          ) : (
            <div className="space-y-4">
              {messages.map((msg) =>
                isUserMessage(msg) ? (
                  <div key={msg.id} className="flex justify-end">
                    <div className="max-w-[85%] rounded-2xl rounded-tr-sm bg-primary px-4 py-2.5 text-sm text-primary-foreground shadow-sm">
                      <MarkdownRenderer content={msg.message.content} isUserMessage />
                    </div>
                  </div>
                ) : (
                  <div key={msg.id} className="flex items-start gap-2">
                    <AkiliOrb glow={akiliPhases.listening.color} className="mt-0.5 h-8 w-8 shrink-0" />
                    <div className="min-w-0 max-w-[90%]">
                      <div className="rounded-2xl rounded-tl-sm bg-card px-4 py-3 shadow-sm">
                        <MarkdownRenderer
                          content={msg.message.content}
                          className="prose prose-sm max-w-none text-foreground"
                          onCitationClick={onCitationClick}
                        />
                      </div>
                      <div className="mt-1">
                        <SaveToNoteButton content={msg.message.content} notebookId={notebookId} />
                      </div>
                    </div>
                  </div>
                ),
              )}

              {pending && (
                <div className="flex justify-end">
                  <div className="max-w-[85%] rounded-2xl rounded-tr-sm bg-primary px-4 py-2.5 text-sm text-primary-foreground shadow-sm">
                    <MarkdownRenderer content={pending} isUserMessage />
                  </div>
                </div>
              )}

              {(waiting || isSending) && (
                <div className="flex items-center gap-2">
                  <AkiliOrb glow={akiliPhases.thinking.color} className="h-8 w-8 shrink-0" />
                  <div className="flex items-center gap-1.5 rounded-2xl rounded-tl-sm bg-card px-4 py-3 shadow-sm">
                    {[0, 0.15, 0.3].map((delay) => (
                      <span
                        key={delay}
                        className="h-2 w-2 animate-bounce rounded-full"
                        style={{ backgroundColor: akiliPhases.thinking.color, animationDelay: `${delay}s` }}
                      />
                    ))}
                  </div>
                </div>
              )}

              {failedText && (
                <div className="flex items-start gap-2">
                  <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-destructive/10">
                    <AlertTriangle className="h-4 w-4 text-destructive" />
                  </span>
                  <div className="rounded-2xl rounded-tl-sm border border-destructive/20 bg-card px-4 py-3 text-sm shadow-sm">
                    <p className="text-foreground">
                      {failedText === 'timeout'
                        ? 'AKILI met trop de temps à répondre. Le service de discussion est peut-être indisponible.'
                        : 'AKILI n’a pas pu répondre : le service de discussion ne répond pas pour le moment.'}
                    </p>
                    {failedText !== 'timeout' && (
                      <button
                        type="button"
                        onClick={() => send(failedText)}
                        className="mt-2 flex items-center gap-1.5 text-xs font-semibold text-primary"
                      >
                        <RotateCcw className="h-3.5 w-3.5" /> Renvoyer ma question
                      </button>
                    )}
                  </div>
                </div>
              )}
              <div ref={bottomRef} />
            </div>
          )}
        </div>
      </div>

      <div className="border-t border-border bg-background/80 px-4 pb-3 pt-3 backdrop-blur">
        <div className="mx-auto w-full max-w-3xl space-y-2">
          {hasConversation && suggestionChips}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              send();
            }}
            className="flex items-end gap-2 rounded-3xl border border-border bg-card p-1.5 pl-2 shadow-sm focus-within:ring-2 focus-within:ring-ring"
          >
            <button
              type="button"
              onClick={() => setShowAdd(true)}
              aria-label="Ajouter un document"
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-muted-foreground hover:bg-secondary"
            >
              <Paperclip className="h-4 w-4" />
            </button>
            <textarea
              ref={inputRef}
              rows={1}
              value={message}
              onChange={(e) => {
                setMessage(e.target.value);
                e.target.style.height = 'auto';
                e.target.style.height = `${Math.min(e.target.scrollHeight, 160)}px`;
              }}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && !e.shiftKey) {
                  e.preventDefault();
                  send();
                }
              }}
              placeholder={placeholder}
              disabled={!ready}
              aria-label="Ta question"
              className="max-h-40 min-h-10 flex-1 resize-none bg-transparent py-2.5 text-sm text-foreground outline-none placeholder:text-muted-foreground disabled:cursor-not-allowed"
            />
            <button
              type="submit"
              disabled={!message.trim() || !ready || busy}
              aria-label="Envoyer"
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground transition-opacity disabled:opacity-40"
            >
              {busy ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
            </button>
          </form>
          <p className="text-center text-[11px] text-muted-foreground">AKILI peut se tromper : vérifie avec ton cours ou ton professeur.</p>
        </div>
      </div>

      <AddSourcesDialog open={showAdd} onOpenChange={setShowAdd} notebookId={notebookId} />
      <Sheet open={summaryPanel} onOpenChange={setSummaryPanel}>
        <SheetContent side="right" className="w-full overflow-y-auto sm:max-w-lg">
          <SheetHeader className="text-left">
            <SheetTitle>Résumé du cours</SheetTitle>
            <SheetDescription>{notebook?.title || 'Cours sans titre'}</SheetDescription>
          </SheetHeader>
          <div className="mt-4">
            {summary ? (
              <ContentBlocks blocks={summary.blocks} keyTerms={summary.keyTerms} />
            ) : (
              <MarkdownRenderer content={notebook?.description ?? ''} className="prose prose-sm max-w-none text-foreground" />
            )}
          </div>
          {ready && (notebook?.example_questions?.length ?? 0) > 0 && (
            <div className="mt-6">
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">Questions pour t’aider</p>
              <div className="flex flex-col gap-2">
                {notebook!.example_questions!.map((q) => (
                  <button
                    key={q}
                    type="button"
                    disabled={busy}
                    onClick={() => {
                      setSummaryPanel(false);
                      pickSuggestion(q);
                    }}
                    className="flex items-center gap-1.5 rounded-2xl border border-border bg-card px-3.5 py-2 text-left text-sm text-foreground hover:bg-secondary disabled:opacity-50"
                  >
                    <Sparkles className="h-3.5 w-3.5 shrink-0 text-brand" />
                    {q}
                  </button>
                ))}
              </div>
            </div>
          )}
        </SheetContent>
      </Sheet>

      <AlertDialog open={confirmReset} onOpenChange={setConfirmReset}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Commencer une nouvelle discussion ?</AlertDialogTitle>
            <AlertDialogDescription>
              Les messages de cette discussion seront effacés. Les notes que tu as enregistrées restent dans le Studio.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction
              onClick={() => {
                if (notebookId) deleteChatHistory(notebookId);
                setUsedSuggestions(new Set());
                setFailedText(null);
              }}
            >
              Effacer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
};

export default ChatArea;
