import { Link } from 'react-router-dom';
import { ChevronRight, Library, Settings2, Users } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useAdminStats } from '@/hooks/api/useAdmin';

const Stat = ({ label, value }: { label: string; value: number }) => (
  <div className="rounded-3xl border border-border bg-card p-4">
    <p className="text-2xl font-bold text-foreground">{value}</p>
    <p className="text-xs text-muted-foreground">{label}</p>
  </div>
);

const shortcuts = [
  { to: '/admin/eleves', label: 'Élèves inscrits', description: 'Liste, classe, progression, accords', icon: Users },
  { to: '/admin/catalogue', label: 'Catalogue', description: 'Matières, classes et programmes', icon: Library },
  { to: '/admin/reglages', label: 'Réglages', description: 'Barème XP, niveaux, documents juridiques', icon: Settings2 },
];

/** Tableau de bord du gestionnaire : chiffres clés et accès aux écrans de gestion. */
const AdminDashboard = () => {
  const { data: stats, isLoading, error, refetch } = useAdminStats();

  return (
    <AdminShell>
      <h1 className="mb-5 text-xl font-semibold text-foreground">Tableau de bord</h1>

      {isLoading ? (
        <LoadingBlock />
      ) : error || !stats ? (
        <ErrorBlock error={error} onRetry={() => refetch()} />
      ) : (
        <>
          <div className="grid grid-cols-2 gap-3">
            <Stat label="Élèves inscrits" value={stats.students} />
            <Stat label="Actifs sur 7 jours" value={stats.activeStudentsLast7Days} />
            <Stat label="Séances terminées (7 j)" value={stats.sessionsCompletedLast7Days} />
            <Stat label="Quiz terminés (7 j)" value={stats.quizzesCompletedLast7Days} />
          </div>

          {stats.studentsByGrade.length > 0 && (
            <section className="mt-5 rounded-3xl border border-border bg-card p-4">
              <h2 className="mb-3 text-sm font-semibold text-foreground">Élèves par classe</h2>
              <ul className="space-y-2">
                {stats.studentsByGrade.map((g) => {
                  const percent = stats.students > 0 ? Math.round((g.students / stats.students) * 100) : 0;
                  return (
                    <li key={g.gradeCode}>
                      <Link to={g.gradeCode ? `/admin/eleves?grade=${encodeURIComponent(g.gradeCode)}` : '/admin/eleves'} className="block">
                        <div className="mb-1 flex justify-between text-sm">
                          <span className="text-foreground">{g.gradeLabel}</span>
                          <span className="text-muted-foreground">{g.students}</span>
                        </div>
                        <div className="h-2 overflow-hidden rounded-full bg-secondary">
                          <div className="h-full rounded-full bg-primary" style={{ width: `${percent}%` }} />
                        </div>
                      </Link>
                    </li>
                  );
                })}
              </ul>
            </section>
          )}
        </>
      )}

      <ul className="mt-5 space-y-2">
        {shortcuts.map(({ to, label, description, icon: Icon }) => (
          <li key={to}>
            <Link to={to} className="flex items-center gap-3 rounded-3xl border border-border bg-card p-4">
              <Icon className="h-5 w-5 text-primary" />
              <span className="flex-1">
                <span className="block text-sm font-semibold text-foreground">{label}</span>
                <span className="text-xs text-muted-foreground">{description}</span>
              </span>
              <ChevronRight className="h-4 w-4 text-muted-foreground" />
            </Link>
          </li>
        ))}
      </ul>
    </AdminShell>
  );
};

export default AdminDashboard;
