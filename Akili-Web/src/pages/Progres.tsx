import { Flame, Star, Trophy } from 'lucide-react';
import { Link } from 'react-router-dom';
import AppShell from '@/components/layout/AppShell';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { useProgress } from '@/hooks/api/useProgress';

const dayLabel = (iso: string) =>
  new Date(`${iso}T12:00:00`).toLocaleDateString('fr-FR', { weekday: 'short' }).replace('.', '');

const dateLabel = (iso: string) =>
  new Date(iso).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

/** Progression : niveau, XP, série de jours, activité de la semaine, XP par matière. */
const Progres = () => {
  const { data: progress, isLoading, error, refetch } = useProgress();

  if (isLoading) return <AppShell><LoadingBlock /></AppShell>;
  if (error || !progress) return <AppShell><ErrorBlock error={error} onRetry={() => refetch()} /></AppShell>;

  const { summary, streak } = progress;
  const maxDay = Math.max(1, ...progress.last7Days.map((d) => d.xp));

  return (
    <AppShell title="AKILI">
      <h1 className="mb-6 text-xl font-semibold text-foreground">Ma progression</h1>

      <section className="rounded-3xl bg-primary px-5 py-5 text-primary-foreground">
        <div className="flex items-center gap-3">
          <span className="flex h-12 w-12 items-center justify-center rounded-full bg-primary-foreground/15">
            <Star className="h-6 w-6" />
          </span>
          <div className="flex-1">
            <p className="text-xs uppercase tracking-wide opacity-80">Niveau {summary.level?.level ?? 1}</p>
            <p className="text-lg font-semibold">{summary.level?.title}</p>
          </div>
          <p className="text-2xl font-bold">{summary.totalXp} XP</p>
        </div>
        <div className="mt-4 h-2.5 overflow-hidden rounded-full bg-primary-foreground/20">
          <div className="h-full rounded-full bg-primary-foreground" style={{ width: `${summary.progressPercent}%` }} />
        </div>
        <p className="mt-2 text-xs opacity-80">
          {summary.nextLevel
            ? `Encore ${summary.xpToNextLevel} XP pour devenir « ${summary.nextLevel.title} »`
            : 'Niveau maximum atteint, bravo !'}
        </p>
      </section>

      <div className="mt-4 grid grid-cols-2 gap-3">
        <div className="rounded-3xl border border-border bg-card p-4">
          <Flame className={streak.activeToday ? 'h-5 w-5 text-orange-500' : 'h-5 w-5 text-muted-foreground'} />
          <p className="mt-2 text-2xl font-bold text-foreground">
            {streak.current} jour{streak.current > 1 ? 's' : ''}
          </p>
          <p className="text-xs text-muted-foreground">
            {streak.activeToday ? 'Série en cours' : streak.current > 0 ? 'Révise aujourd’hui pour la garder' : 'Lance ta série !'}
          </p>
        </div>
        <div className="rounded-3xl border border-border bg-card p-4">
          <Trophy className="h-5 w-5 text-brand" />
          <p className="mt-2 text-2xl font-bold text-foreground">{progress.attemptsCompleted}</p>
          <p className="text-xs text-muted-foreground">
            séance{progress.attemptsCompleted > 1 ? 's' : ''}
            {progress.averageScore !== null ? ` · ${progress.averageScore} % de réussite` : ''}
          </p>
        </div>
      </div>

      <section className="mt-4 rounded-3xl border border-border bg-card p-4">
        <h2 className="mb-3 text-sm font-semibold text-foreground">Cette semaine</h2>
        <div className="flex h-28 items-end gap-2">
          {progress.last7Days.map((day) => (
            <div key={day.date} className="flex flex-1 flex-col items-center gap-1">
              <span className="text-[10px] text-muted-foreground">{day.xp > 0 ? day.xp : ''}</span>
              <div
                className="w-full rounded-t-lg bg-primary/80"
                style={{ height: `${Math.max(4, (day.xp / maxDay) * 80)}px`, opacity: day.xp > 0 ? 1 : 0.2 }}
              />
              <span className="text-[10px] capitalize text-muted-foreground">{dayLabel(day.date)}</span>
            </div>
          ))}
        </div>
      </section>

      <section className="mt-4 rounded-3xl border border-border bg-card p-4">
        <h2 className="mb-3 text-sm font-semibold text-foreground">Par matière</h2>
        {progress.subjects.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Termine ta première séance depuis <Link to="/cours" className="text-primary underline">tes cours</Link> pour voir
            tes points ici.
          </p>
        ) : (
          <ul className="space-y-3">
            {progress.subjects.map(({ subject, xp, attemptsCompleted, averageScore }) => (
              <li key={subject.code} className="flex items-center gap-3">
                <SubjectBadge subject={subject} size="sm" />
                <span className="flex-1">
                  <span className="block text-sm font-medium text-foreground">{subject.label}</span>
                  <span className="text-xs text-muted-foreground">
                    {attemptsCompleted} séance{attemptsCompleted > 1 ? 's' : ''}
                    {averageScore !== null ? ` · ${averageScore} %` : ''}
                  </span>
                </span>
                <span className="text-sm font-semibold text-foreground">{xp} XP</span>
              </li>
            ))}
          </ul>
        )}
      </section>

      {progress.recentActivity.length > 0 && (
        <section className="mt-4 rounded-3xl border border-border bg-card p-4">
          <h2 className="mb-3 text-sm font-semibold text-foreground">Derniers points gagnés</h2>
          <ul className="space-y-2">
            {progress.recentActivity.map((event, i) => (
              <li key={`${event.at}-${i}`} className="flex items-center justify-between text-sm">
                <span>
                  <span className="text-foreground">{event.label}</span>
                  <span className="ml-2 text-xs text-muted-foreground">{dateLabel(event.at)}</span>
                </span>
                <span className={event.amount >= 0 ? 'font-medium text-emerald-700' : 'font-medium text-red-600'}>
                  {event.amount >= 0 ? '+' : ''}
                  {event.amount}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}
    </AppShell>
  );
};

export default Progres;
