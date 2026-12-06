import React, { useState } from 'react';
import { ArrowLeft, Pencil } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { Input } from '@/components/ui/input';
import { useNotebookUpdate } from '@/hooks/useNotebookUpdate';

interface NotebookHeaderProps {
  title: string;
  notebookId?: string;
  /** Matière du cours : le retour ramène à la liste des cours de cette matière. */
  subjectCode?: string | null;
}

/** En-tête d'un cours : retour, titre modifiable (clic). Pas de menu profil : on est dans l'espace élève. */
const NotebookHeader = ({ title, notebookId, subjectCode }: NotebookHeaderProps) => {
  const navigate = useNavigate();
  const [isEditing, setIsEditing] = useState(false);
  const [editedTitle, setEditedTitle] = useState(title);
  const { updateNotebook, isUpdating } = useNotebookUpdate();

  const startEditing = () => {
    if (!notebookId) return;
    setEditedTitle(title);
    setIsEditing(true);
  };

  const submit = () => {
    if (notebookId && editedTitle.trim() && editedTitle !== title) {
      updateNotebook({ id: notebookId, updates: { title: editedTitle.trim() } });
    }
    setIsEditing(false);
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter') submit();
    else if (e.key === 'Escape') {
      setEditedTitle(title);
      setIsEditing(false);
    }
  };

  return (
    <header className="flex items-center gap-3 border-b border-border bg-card px-4 py-3 md:px-6">
      <button
        type="button"
        onClick={() => navigate(subjectCode ? `/cours/${subjectCode}` : '/cours')}
        aria-label="Retour aux cours"
        className="flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-full bg-background"
      >
        <ArrowLeft className="h-4 w-4" />
      </button>
      <span className="hidden font-serif text-lg tracking-wide text-brand sm:inline">AKILI</span>
      {isEditing ? (
        <Input
          value={editedTitle}
          onChange={(e) => setEditedTitle(e.target.value)}
          onKeyDown={handleKeyDown}
          onBlur={submit}
          aria-label="Titre du cours"
          className="h-9 flex-1 rounded-xl border-border bg-background text-base font-semibold"
          autoFocus
          disabled={isUpdating}
        />
      ) : (
        <button
          type="button"
          onClick={startEditing}
          title="Renommer le cours"
          className="group flex min-w-0 flex-1 items-center gap-2 rounded-xl px-2 py-1 text-left hover:bg-secondary"
        >
          <span className="truncate text-base font-semibold text-foreground">{title}</span>
          <Pencil className="h-3.5 w-3.5 flex-shrink-0 text-muted-foreground opacity-0 transition-opacity group-hover:opacity-100" />
        </button>
      )}
    </header>
  );
};

export default NotebookHeader;
