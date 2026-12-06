import { Link, useNavigate } from 'react-router-dom';
import { toast } from 'sonner';
import AppShell from '@/components/layout/AppShell';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useProfile } from '@/hooks/api/useProfile';
import { useNotebooks } from '@/hooks/useNotebooks';
import { useNotebookUpdate } from '@/hooks/useNotebookUpdate';

/** Matières suivies par l'élève (profil backend) et nombre de cours importés dans chacune (notebooks Supabase). */
const Cours = () => {
  const navigate = useNavigate();
  const { data: profile, isLoading, error, refetch } = useProfile();
  const { notebooks } = useNotebooks();
  const { updateNotebook } = useNotebookUpdate();

  if (isLoading) return <AppShell><LoadingBlock /></AppShell>;
  if (error || !profile) return <AppShell><ErrorBlock error={error} onRetry={() => refetch()} /></AppShell>;

  const countBySubject = new Map<string, number>();
  notebooks.forEach((n) => {
    if (n.subject_code) countBySubject.set(n.subject_code, (countBySubject.get(n.subject_code) ?? 0) + 1);
  });
  const followed = new Set(profile.subjects.map((s) => s.code));
  const unclassified = notebooks.filter((n) => !n.subject_code || !followed.has(n.subject_code));

  const classify = (notebookId: string, subjectCode: string) =>
    updateNotebook(
      { id: notebookId, updates: { subject_code: subjectCode } },
      { onSuccess: () => toast.success('Cours rangé') },
    );

  return (
    <AppShell title="AKILI">
      <div className="mb-6 text-center">
        <h1 className="text-xl font-semibold text-foreground">Mes cours</h1>
        {profile.grade && <p className="text-sm text-muted-foreground">{profile.grade.code}</p>}
      </div>

      {profile.subjects.length === 0 ? (
        <div className="rounded-3xl border border-border bg-card px-6 py-10 text-center">
          <p className="text-sm text-foreground">Choisis d’abord les matières que tu suis.</p>
          <Link to="/profil" className="mt-4 inline-block rounded-full bg-primary px-5 py-2 text-sm font-semibold text-primary-foreground">
            Choisir mes matières
          </Link>
        </div>
      ) : (
        <div className="grid grid-cols-2 gap-4">
          {profile.subjects.map((subject) => {
            const count = countBySubject.get(subject.code) ?? 0;
            return (
              <button
                key={subject.code}
                type="button"
                onClick={() => navigate(`/cours/${subject.code}`)}
                className="flex flex-col items-center gap-3 rounded-3xl border border-border bg-card px-4 py-6 text-center shadow-sm transition-transform hover:-translate-y-0.5 hover:shadow-md"
              >
                <SubjectBadge subject={subject} size="lg" />
                <span className="text-sm font-medium text-foreground">{subject.label}</span>
                <span className="text-xs text-muted-foreground">
                  {count === 0 ? 'Aucun cours' : `${count} cours`}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {unclassified.length > 0 && profile.subjects.length > 0 && (
        <section className="mt-8 rounded-3xl bg-muted p-5">
          <h2 className="mb-1 text-base font-bold text-foreground">Cours à ranger</h2>
          <p className="mb-4 text-sm text-muted-foreground">Indique la matière pour pouvoir réviser ces cours.</p>
          <ul className="space-y-3">
            {unclassified.map((notebook) => (
              <li key={notebook.id} className="flex items-center gap-3 rounded-2xl bg-card px-4 py-3">
                <span className="flex-1 truncate text-sm text-foreground">{notebook.title}</span>
                <select
                  aria-label={`Matière de ${notebook.title}`}
                  defaultValue=""
                  onChange={(e) => e.target.value && classify(notebook.id, e.target.value)}
                  className="rounded-xl border border-border bg-background px-2 py-1.5 text-sm"
                >
                  <option value="" disabled>
                    Matière…
                  </option>
                  {profile.subjects.map((s) => (
                    <option key={s.code} value={s.code}>
                      {s.label}
                    </option>
                  ))}
                </select>
              </li>
            ))}
          </ul>
        </section>
      )}
    </AppShell>
  );
};

export default Cours;
