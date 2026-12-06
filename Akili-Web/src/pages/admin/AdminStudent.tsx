import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import SubjectBadge from '@/components/subjects/SubjectBadge';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { legalTypeLabel } from '@/hooks/api/useLegal';
import { useAdjustXp, useAdminStudent } from '@/hooks/api/useAdmin';
import { card, input, notify } from '@/components/admin/admin-ui';

const formatDate = (value: string | null) => (value ? new Date(value).toLocaleDateString('fr-FR') : '—');

/** Fiche élève (lecture seule, sauf correction d'XP tracée). */
const AdminStudent = () => {
  const { userId } = useParams();
  const navigate = useNavigate();
  const { data, isLoading, error, refetch } = useAdminStudent(userId);
  const adjust = useAdjustXp();
  const [amount, setAmount] = useState('');
  const [note, setNote] = useState('');

  const back = (
    <button
      type="button"
      onClick={() => navigate('/admin/eleves')}
      aria-label="Retour à la liste"
      className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm"
    >
      <ArrowLeft className="h-4 w-4" />
    </button>
  );

  if (isLoading) return <AdminShell><LoadingBlock /></AdminShell>;
  if (error || !data) {
    return (
      <AdminShell>
        <div className="mb-4">{back}</div>
        <ErrorBlock error={error} onRetry={() => refetch()} />
      </AdminShell>
    );
  }

  const { student, subjects, progress, consents } = data;
  const parsedAmount = Number(amount);
  const canAdjust = amount.trim() !== '' && Number.isInteger(parsedAmount) && parsedAmount !== 0 && note.trim().length > 0;

  return (
    <AdminShell>
      <div className="mb-5 flex items-center gap-3">
        {back}
        <div className="min-w-0">
          <h1 className="truncate text-xl font-semibold text-foreground">{student.firstName ?? 'Sans prénom'}</h1>
          <p className="truncate text-xs text-muted-foreground">
            {student.grade?.code ?? 'Classe non renseignée'} · {student.email ?? 'email inconnu'}
          </p>
        </div>
      </div>

      <div className="space-y-4">
        <section className={card}>
          <div className="grid grid-cols-3 gap-2 text-center">
            <div>
              <p className="text-xl font-bold text-foreground">{progress.summary.level?.level ?? student.level}</p>
              <p className="text-xs text-muted-foreground">{progress.summary.level?.title ?? 'Niveau'}</p>
            </div>
            <div>
              <p className="text-xl font-bold text-foreground">{progress.summary.totalXp}</p>
              <p className="text-xs text-muted-foreground">XP</p>
            </div>
            <div>
              <p className="text-xl font-bold text-foreground">{progress.streak.current}</p>
              <p className="text-xs text-muted-foreground">jours d’affilée</p>
            </div>
          </div>
          <p className="mt-3 text-center text-xs text-muted-foreground">
            {progress.attemptsCompleted} séances et quiz terminés
            {progress.averageScore !== null && ` · moyenne ${progress.averageScore} %`} · inscrit le {formatDate(student.registeredAt)}
          </p>
        </section>

        <section className={card}>
          <h2 className="mb-3 text-sm font-semibold text-foreground">Matières suivies</h2>
          {subjects.length === 0 ? (
            <p className="text-xs text-muted-foreground">Aucune matière choisie.</p>
          ) : (
            <ul className="space-y-2">
              {subjects.map((subject) => {
                const stats = progress.subjects.find((p) => p.subject.code === subject.code);
                return (
                  <li key={subject.code} className="flex items-center gap-3">
                    <SubjectBadge subject={subject} size="sm" />
                    <span className="flex-1 text-sm text-foreground">{subject.label}</span>
                    <span className="text-xs text-muted-foreground">
                      {stats ? `${stats.xp} XP · ${stats.attemptsCompleted} terminés${stats.averageScore !== null ? ` · ${stats.averageScore} %` : ''}` : 'pas encore d’activité'}
                    </span>
                  </li>
                );
              })}
            </ul>
          )}
        </section>

        <section className={card}>
          <h2 className="mb-3 text-sm font-semibold text-foreground">Accords enregistrés</h2>
          {consents.length === 0 ? (
            <p className="text-xs text-muted-foreground">Aucun accord enregistré.</p>
          ) : (
            <ul className="space-y-1 text-sm">
              {consents.map((c) => (
                <li key={c.document.id}>
                  <Link to={`/legal/${c.document.id}`} className="text-primary underline">
                    {legalTypeLabel[c.document.type]}
                  </Link>{' '}
                  <span className="text-muted-foreground">
                    v{c.document.version}, {c.method === 'SIGNUP' ? 'à l’inscription' : 'dans l’appli'} le {formatDate(c.acceptedAt)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className={`${card} space-y-3`}>
          <h2 className="text-sm font-semibold text-foreground">Corriger les XP</h2>
          <p className="text-xs text-muted-foreground">Pour le support (bug, compensation). Visible par l’élève dans son activité, avec la note.</p>
          <div className="flex flex-wrap gap-2">
            <input
              type="number"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              placeholder="+50 ou -20"
              aria-label="Montant"
              className={`${input} w-28`}
            />
            <input value={note} onChange={(e) => setNote(e.target.value)} placeholder="Motif" aria-label="Motif" maxLength={255} className={`${input} flex-1`} />
            <button
              type="button"
              disabled={!canAdjust || adjust.isPending}
              onClick={() =>
                adjust.mutate(
                  { userId: student.userId, amount: parsedAmount, note: note.trim() },
                  { ...notify, onSuccess: () => { notify.onSuccess(); setAmount(''); setNote(''); } },
                )
              }
              className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              Appliquer
            </button>
          </div>
        </section>
      </div>
    </AdminShell>
  );
};

export default AdminStudent;
