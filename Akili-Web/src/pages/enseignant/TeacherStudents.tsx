import { Link } from 'react-router-dom';
import { ChevronRight, Users } from 'lucide-react';
import { TeacherShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useTeacherAccount, useTeacherStudents } from '@/hooks/api/useTeacher';

/** Élèves suivis par l'enseignant spécialisé, avec l'état de leur adaptation. */
const TeacherStudents = () => {
  const { data: account } = useTeacherAccount();
  const { data: students, isLoading, error, refetch } = useTeacherStudents();

  return (
    <TeacherShell>
      <h1 className="text-xl font-semibold text-foreground">Mes élèves</h1>
      {account && account.establishments.length > 0 && (
        <p className="mb-4 text-sm text-muted-foreground">{account.establishments.join(' · ')}</p>
      )}

      {isLoading && <LoadingBlock />}
      {error && <ErrorBlock error={error} onRetry={() => refetch()} />}

      {students && students.length === 0 && (
        <div className="flex flex-col items-center gap-3 rounded-3xl border border-dashed border-border bg-card p-8 text-center">
          <Users className="h-8 w-8 text-muted-foreground" />
          <p className="text-sm text-muted-foreground">
            Aucun élève ne t’est encore confié. L’établissement te les attribue depuis son espace de gestion.
          </p>
        </div>
      )}

      {students && students.length > 0 && (
        <ul className="space-y-2">
          {students.map((s) => (
            <li key={s.userId}>
              <Link
                to={`/enseignant/eleves/${s.userId}`}
                className="flex items-center gap-3 rounded-3xl border border-border bg-card p-4 transition-colors hover:bg-secondary"
              >
                <div className="min-w-0 flex-1">
                  <p className="truncate font-semibold text-foreground">{s.firstName ?? 'Sans prénom'}</p>
                  <p className="truncate text-xs text-muted-foreground">
                    {s.gradeCode ?? 'Classe non renseignée'}
                    {s.establishmentName ? ` · ${s.establishmentName}` : ''}
                  </p>
                  {s.profileLabels.length > 0 && (
                    <p className="mt-1 flex flex-wrap gap-1">
                      {s.profileLabels.map((label) => (
                        <span key={label} className="rounded-full bg-secondary px-2 py-0.5 text-[11px] font-medium text-foreground">
                          {label}
                        </span>
                      ))}
                    </p>
                  )}
                </div>
                <span
                  className={
                    s.adaptationEnabled
                      ? 'rounded-full bg-primary/10 px-2.5 py-1 text-xs font-semibold text-primary'
                      : 'rounded-full bg-muted px-2.5 py-1 text-xs text-muted-foreground'
                  }
                >
                  {s.adaptationEnabled ? 'Adaptation active' : 'Sans adaptation'}
                </span>
                <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground" />
              </Link>
            </li>
          ))}
        </ul>
      )}
    </TeacherShell>
  );
};

export default TeacherStudents;
