import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { ChevronRight, Search } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useCatalog } from '@/hooks/api/useCatalog';
import { useAdminStudents } from '@/hooks/api/useAdmin';
import { input } from '@/components/admin/admin-ui';

const formatDate = (value: string | null) =>
  value ? new Date(value).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' }) : 'jamais';

/** Élèves inscrits : recherche (prénom ou email du parent) et filtre par classe. */
const AdminStudents = () => {
  const [params, setParams] = useSearchParams();
  const grade = params.get('grade') ?? '';
  const [search, setSearch] = useState(params.get('q') ?? '');
  const [debounced, setDebounced] = useState(search);
  const { data: catalog } = useCatalog();
  const { data: students, isLoading, error, refetch, isFetching } = useAdminStudents(debounced, grade);

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(search), 300);
    return () => clearTimeout(timer);
  }, [search]);

  const setGrade = (value: string) => {
    const next = new URLSearchParams(params);
    if (value) next.set('grade', value);
    else next.delete('grade');
    setParams(next, { replace: true });
  };

  return (
    <AdminShell>
      <h1 className="mb-4 text-xl font-semibold text-foreground">Élèves inscrits</h1>

      <div className="mb-4 flex flex-col gap-2 sm:flex-row">
        <label className="relative flex-1">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Prénom ou email du parent"
            aria-label="Rechercher un élève"
            className={`${input} w-full bg-card pl-9`}
          />
        </label>
        <select value={grade} onChange={(e) => setGrade(e.target.value)} aria-label="Classe" className={`${input} bg-card`}>
          <option value="">Toutes les classes</option>
          {catalog?.grades.map((g) => (
            <option key={g.code} value={g.code}>
              {g.code}
            </option>
          ))}
        </select>
      </div>

      {isLoading ? (
        <LoadingBlock />
      ) : error || !students ? (
        <ErrorBlock error={error} onRetry={() => refetch()} />
      ) : students.length === 0 ? (
        <p className="rounded-3xl border border-border bg-card px-6 py-10 text-center text-sm text-muted-foreground">Aucun élève ne correspond.</p>
      ) : (
        <>
          <p className={`mb-2 text-xs text-muted-foreground ${isFetching ? 'opacity-50' : ''}`}>
            {students.length} élève{students.length > 1 ? 's' : ''}
          </p>
          <ul className="space-y-2">
            {students.map((s) => (
              <li key={s.userId}>
                <Link to={`/admin/eleves/${s.userId}`} className="flex items-center gap-3 rounded-3xl border border-border bg-card p-4">
                  <span className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-full bg-secondary text-sm font-semibold text-foreground">
                    {(s.firstName ?? s.email ?? '?').slice(0, 1).toUpperCase()}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-sm font-semibold text-foreground">
                      {s.firstName ?? 'Sans prénom'} {s.grade && <span className="font-normal text-muted-foreground">· {s.grade.code}</span>}
                    </span>
                    <span className="block truncate text-xs text-muted-foreground">{s.email ?? '—'}</span>
                    <span className="block text-xs text-muted-foreground">
                      Niv. {s.level} · {s.totalXp} XP · {s.sessionsCompleted} séance{s.sessionsCompleted > 1 ? 's' : ''} · dernière activité{' '}
                      {formatDate(s.lastActivityAt)}
                    </span>
                  </span>
                  {s.adaptationActive && (
                    <span className="shrink-0 rounded-full bg-secondary px-2 py-0.5 text-[11px] font-medium text-foreground">Adaptation</span>
                  )}
                  <ChevronRight className="h-4 w-4 flex-shrink-0 text-muted-foreground" />
                </Link>
              </li>
            ))}
          </ul>
        </>
      )}
    </AdminShell>
  );
};

export default AdminStudents;
