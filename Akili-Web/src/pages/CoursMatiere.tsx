import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, FileText, ListChecks, Plus, Sparkles, Trash2 } from 'lucide-react';
import { toast } from 'sonner';
import AppShell from '@/components/layout/AppShell';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import GenerationOverlay from '@/components/session/GenerationOverlay';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { AppError, errorMessage } from '@/lib/error-message';
import { useCatalog } from '@/hooks/api/useCatalog';
import { SESSION_UNAVAILABLE, useGenerateSession, useSessionAvailability } from '@/hooks/api/useSessions';
import ComingSoonBadge from '@/components/session/ComingSoonBadge';
import { ApiError } from '@/lib/api-client';
import { useQueryClient } from '@tanstack/react-query';
import { useGenerateStudioQuiz } from '@/hooks/api/useStudioQuizzes';
import { useNotebooks } from '@/hooks/useNotebooks';
import { useNotebookDelete } from '@/hooks/useNotebookDelete';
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

/**
 * Cours d'une matière : réviser (séance générée par le backend), s'entraîner (quiz du workflow de l'équipe),
 * ouvrir, ajouter ou supprimer un cours.
 */
type Pending = 'session' | 'quiz';

const CoursMatiere = () => {
  const { subjectCode } = useParams();
  const navigate = useNavigate();
  const { data: catalog, isLoading, error, refetch } = useCatalog();
  const { notebooks, createNotebookAsync, isCreating } = useNotebooks();
  const generateSession = useGenerateSession();
  const generateQuiz = useGenerateStudioQuiz();
  const [generatingKind, setGeneratingKind] = useState<Pending | null>(null);
  const queryClient = useQueryClient();
  const { data: sessionsAvailable = true } = useSessionAvailability();
  const { deleteNotebook, isDeleting } = useNotebookDelete();
  const [toDelete, setToDelete] = useState<{ id: string; title: string } | null>(null);

  if (isLoading) return <AppShell><LoadingBlock /></AppShell>;
  const subject = catalog?.subjects.find((s) => s.code === subjectCode);
  if (error || !subject) {
    return (
      <AppShell>
        <ErrorBlock error={error ?? new AppError('Matière introuvable')} onRetry={error ? () => refetch() : undefined} />
      </AppShell>
    );
  }

  const courses = notebooks.filter((n) => n.subject_code === subject.code);

  const start = async (notebookId: string, kind: Pending) => {
    if (kind === 'session' && !sessionsAvailable) {
      toast('Les séances de révision arrivent bientôt. Tu peux déjà t’entraîner avec un quiz.');
      return;
    }
    setGeneratingKind(kind);
    try {
      if (kind === 'session') {
        const session = await generateSession.mutateAsync({ notebookId });
        navigate(`/session/${session.id}`);
      } else {
        const quizId = await generateQuiz.mutateAsync({ notebookId });
        if (quizId) navigate(`/notebook/${notebookId}/quiz/${quizId}`);
        else {
          toast.success('Le quiz est en préparation : retrouve-le dans l’onglet Réviser du cours.');
          navigate(`/notebook/${notebookId}?section=studio`);
        }
      }
    } catch (e) {
      if (e instanceof ApiError && e.code === SESSION_UNAVAILABLE) {
        queryClient.invalidateQueries({ queryKey: ['sessions', 'availability'] });
        toast(errorMessage(e));
      } else toast.error(errorMessage(e));
    } finally {
      setGeneratingKind(null);
    }
  };

  const addCourse = async () => {
    try {
      const notebook = await createNotebookAsync({ title: `Nouveau cours de ${subject.label}`, subject_code: subject.code });
      navigate(`/notebook/${notebook.id}`);
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  return (
    <AppShell title="AKILI">
      {generatingKind && (
        <GenerationOverlay label={generatingKind === 'session' ? 'AKILI prépare ta séance…' : 'AKILI prépare ton quiz…'} />
      )}

      <div className="mb-6 flex items-center gap-3">
        <button
          type="button"
          onClick={() => navigate('/cours')}
          aria-label="Retour"
          className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm"
        >
          <ArrowLeft className="h-4 w-4" />
        </button>
        <SubjectBadge subject={subject} />
        <h1 className="text-lg font-semibold text-foreground">{subject.label}</h1>
      </div>

      {courses.length === 0 ? (
        <div className="rounded-3xl border border-border bg-card px-6 py-10 text-center">
          <p className="text-sm text-foreground">Pas encore de cours en {subject.label}.</p>
          <p className="mt-1 text-sm text-muted-foreground">Ajoute ton cours (PDF, texte, lien…) et AKILI te fera réviser dessus.</p>
        </div>
      ) : (
        <ul className="space-y-3">
          {courses.map((course) => {
            const sourceCount = (course as { sources?: { count: number }[] }).sources?.[0]?.count ?? 0;
            return (
              <li key={course.id} className="rounded-3xl border border-border bg-card p-4 shadow-sm">
                <div className="flex items-center gap-2">
                  <Link to={`/notebook/${course.id}`} className="flex flex-1 items-center gap-3">
                    <FileText className="h-5 w-5 text-muted-foreground" />
                    <span className="flex-1">
                      <span className="block text-sm font-semibold text-foreground">{course.title}</span>
                      <span className="text-xs text-muted-foreground">
                        {sourceCount === 0 ? 'Aucun document' : `${sourceCount} document${sourceCount > 1 ? 's' : ''}`}
                      </span>
                    </span>
                  </Link>
                  <button
                    type="button"
                    onClick={() => setToDelete({ id: course.id, title: course.title })}
                    disabled={isDeleting || !!generatingKind}
                    aria-label={`Supprimer le cours ${course.title}`}
                    className="flex h-9 w-9 items-center justify-center rounded-full text-muted-foreground hover:bg-destructive/10 hover:text-destructive disabled:opacity-50"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
                <div className="mt-3 grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    disabled={sourceCount === 0 || !!generatingKind}
                    onClick={() => start(course.id, 'session')}
                    aria-disabled={!sessionsAvailable}
                    className={
                      sessionsAvailable
                        ? 'flex items-center justify-center gap-2 rounded-full bg-primary px-3 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-50'
                        : 'flex items-center justify-center gap-2 rounded-full bg-secondary px-3 py-2.5 text-sm font-semibold text-muted-foreground disabled:opacity-50'
                    }
                  >
                    <Sparkles className="h-4 w-4" /> Réviser
                    {!sessionsAvailable && <ComingSoonBadge />}
                  </button>
                  <button
                    type="button"
                    disabled={sourceCount === 0 || !!generatingKind}
                    onClick={() => start(course.id, 'quiz')}
                    className="flex items-center justify-center gap-2 rounded-full bg-secondary px-3 py-2.5 text-sm font-semibold text-foreground disabled:opacity-50"
                  >
                    <ListChecks className="h-4 w-4" /> Quiz
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}

      <button
        type="button"
        onClick={addCourse}
        disabled={isCreating}
        className="mt-6 flex w-full items-center justify-center gap-2 rounded-full border border-dashed border-border px-4 py-3 text-sm font-medium text-foreground disabled:opacity-50"
      >
        <Plus className="h-4 w-4" /> Ajouter un cours
      </button>

      <AlertDialog open={!!toDelete} onOpenChange={(open) => !open && setToDelete(null)}>
        <AlertDialogContent className="rounded-3xl">
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer « {toDelete?.title} » ?</AlertDialogTitle>
            <AlertDialogDescription>
              Ses documents, ses quiz et ses séances de révision seront supprimés définitivement. Les XP que tu as déjà gagnés
              restent acquis.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel className="rounded-full">Annuler</AlertDialogCancel>
            <AlertDialogAction
              className="rounded-full bg-destructive text-destructive-foreground hover:bg-destructive/90"
              onClick={() => toDelete && deleteNotebook(toDelete.id)}
            >
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </AppShell>
  );
};

export default CoursMatiere;
