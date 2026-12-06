import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Trash2, UserMinus } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { card, input, notify } from '@/components/admin/admin-ui';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from '@/components/ui/alert-dialog';
import type { EstablishmentStudent, StaffMember, StaffRole } from '@/lib/api/types';
import {
  staffRoleLabel,
  useAttachStudent,
  useDeleteEstablishment,
  useDetachStudent,
  useEstablishment,
  useInviteStaff,
  useRemoveStaff,
  useSaveEstablishment,
  useSetFollowedStudents,
} from '@/hooks/api/useEstablishments';

/** Élèves suivis par un enseignant spécialisé : cases à cocher parmi les élèves de l'établissement. */
const FollowedStudents = ({
  member,
  students,
  establishmentId,
}: {
  member: StaffMember;
  students: EstablishmentStudent[];
  establishmentId: string;
}) => {
  const setFollowed = useSetFollowedStudents(establishmentId);
  const [selected, setSelected] = useState<string[]>(member.studentIds);
  useEffect(() => setSelected(member.studentIds), [member.studentIds]);
  const dirty = [...selected].sort().join() !== [...member.studentIds].sort().join();

  if (students.length === 0) return <p className="text-xs text-muted-foreground">Rattache d’abord des élèves à l’établissement.</p>;
  return (
    <div className="space-y-2">
      <p className="text-xs font-medium text-muted-foreground">Élèves suivis</p>
      <div className="flex flex-wrap gap-2">
        {students.map((s) => {
          const checked = selected.includes(s.userId);
          return (
            <label key={s.userId} className="flex items-center gap-1.5 rounded-full border border-border px-3 py-1 text-xs">
              <input
                type="checkbox"
                checked={checked}
                onChange={() => setSelected((cur) => (checked ? cur.filter((id) => id !== s.userId) : [...cur, s.userId]))}
                className="h-3.5 w-3.5 accent-primary"
              />
              {s.firstName ?? s.email ?? 'Élève'}
            </label>
          );
        })}
      </div>
      {dirty && (
        <button
          type="button"
          disabled={setFollowed.isPending}
          onClick={() => setFollowed.mutate({ staffId: member.id, userIds: selected }, notify)}
          className="rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-primary-foreground disabled:opacity-50"
        >
          Enregistrer les élèves suivis
        </button>
      )}
    </div>
  );
};

/**
 * Détail d'un établissement : identité, personnels invités par email, élèves rattachés et élèves suivis par
 * chaque enseignant spécialisé. L'administration voit seulement si une adaptation est active, jamais les besoins.
 */
const AdminEstablishment = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data, isLoading, error, refetch } = useEstablishment(id);
  const save = useSaveEstablishment();
  const remove = useDeleteEstablishment();
  const invite = useInviteStaff(id);
  const removeStaff = useRemoveStaff(id);
  const attach = useAttachStudent(id);
  const detach = useDetachStudent(id);

  const [name, setName] = useState('');
  const [city, setCity] = useState('');
  const [active, setActive] = useState(true);
  const [staffEmail, setStaffEmail] = useState('');
  const [staffName, setStaffName] = useState('');
  const [staffRole, setStaffRole] = useState<StaffRole>('SPECIALIST_TEACHER');
  const [studentEmail, setStudentEmail] = useState('');

  useEffect(() => {
    if (data) {
      setName(data.establishment.name);
      setCity(data.establishment.city ?? '');
      setActive(data.establishment.active);
    }
  }, [data]);

  const back = (
    <button
      type="button"
      onClick={() => navigate('/admin/etablissements')}
      aria-label="Retour à la liste"
      className="flex h-9 w-9 items-center justify-center rounded-full bg-card shadow-sm"
    >
      <ArrowLeft className="h-4 w-4" />
    </button>
  );

  if (isLoading) return <AdminShell><LoadingBlock /></AdminShell>;
  if (error || !data || !id) {
    return (
      <AdminShell>
        <div className="mb-4">{back}</div>
        <ErrorBlock error={error} onRetry={() => refetch()} />
      </AdminShell>
    );
  }

  const { establishment, staff, students } = data;
  const identityDirty = name.trim() !== establishment.name || (city.trim() || null) !== establishment.city || active !== establishment.active;

  return (
    <AdminShell>
      <div className="mb-5 flex items-center gap-3">
        {back}
        <h1 className="min-w-0 flex-1 truncate text-xl font-semibold text-foreground">{establishment.name}</h1>
        <AlertDialog>
          <AlertDialogTrigger asChild>
            <button type="button" aria-label="Supprimer l’établissement" className="rounded-full p-2 text-destructive hover:bg-secondary">
              <Trash2 className="h-4 w-4" />
            </button>
          </AlertDialogTrigger>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Supprimer cet établissement ?</AlertDialogTitle>
              <AlertDialogDescription>
                Ses personnels perdent leur accès. Les élèves restent inscrits, sans établissement ; leur profil d’adaptation
                est conservé.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Annuler</AlertDialogCancel>
              <AlertDialogAction onClick={() => remove.mutate(establishment.id, { ...notify, onSuccess: () => navigate('/admin/etablissements') })}>
                Supprimer
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      </div>

      <div className="space-y-4">
        <section className={`${card} space-y-3`}>
          <h2 className="text-sm font-semibold text-foreground">Identité</h2>
          <div className="flex flex-wrap gap-2">
            <input value={name} onChange={(e) => setName(e.target.value)} aria-label="Nom" maxLength={120} className={`${input} flex-1`} />
            <input value={city} onChange={(e) => setCity(e.target.value)} placeholder="Ville" aria-label="Ville" maxLength={80} className={`${input} w-40`} />
          </div>
          <label className="flex items-center gap-2 text-sm text-foreground">
            <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} className="h-4 w-4 accent-primary" />
            Établissement actif
          </label>
          {identityDirty && (
            <button
              type="button"
              disabled={!name.trim() || save.isPending}
              onClick={() => save.mutate({ id: establishment.id, name: name.trim(), city: city.trim() || null, active }, notify)}
              className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              Enregistrer
            </button>
          )}
        </section>

        <section className={`${card} space-y-3`}>
          <h2 className="text-sm font-semibold text-foreground">Personnels</h2>
          <p className="text-xs text-muted-foreground">
            La personne se connecte à Akili avec cet email (compte séparé d’un compte élève). Son accès s’ouvre dès sa première
            connexion.
          </p>
          <div className="flex flex-wrap gap-2">
            <input value={staffEmail} onChange={(e) => setStaffEmail(e.target.value)} type="email" placeholder="Email" aria-label="Email" className={`${input} flex-1`} />
            <input value={staffName} onChange={(e) => setStaffName(e.target.value)} placeholder="Nom affiché" aria-label="Nom affiché" maxLength={80} className={`${input} w-40`} />
            <select value={staffRole} onChange={(e) => setStaffRole(e.target.value as StaffRole)} aria-label="Rôle" className={input}>
              {(Object.keys(staffRoleLabel) as StaffRole[]).map((r) => (
                <option key={r} value={r}>
                  {staffRoleLabel[r]}
                </option>
              ))}
            </select>
            <button
              type="button"
              disabled={!staffEmail.trim() || invite.isPending}
              onClick={() =>
                invite.mutate(
                  { email: staffEmail.trim(), role: staffRole, displayName: staffName.trim() || undefined },
                  { ...notify, onSuccess: () => { notify.onSuccess(); setStaffEmail(''); setStaffName(''); } },
                )
              }
              className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              Inviter
            </button>
          </div>
          {staff.length === 0 && <p className="text-xs text-muted-foreground">Aucun personnel.</p>}
          <ul className="space-y-3">
            {staff.map((m) => (
              <li key={m.id} className="space-y-2 rounded-2xl bg-muted p-3">
                <div className="flex items-start gap-2">
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium text-foreground">{m.displayName ?? m.email}</p>
                    <p className="truncate text-xs text-muted-foreground">
                      {staffRoleLabel[m.role]} · {m.email} · {m.linked ? 'compte relié' : 'pas encore connecté'}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => removeStaff.mutate(m.id, notify)}
                    aria-label={`Retirer ${m.email}`}
                    className="rounded-full p-1.5 text-muted-foreground hover:bg-background hover:text-destructive"
                  >
                    <UserMinus className="h-4 w-4" />
                  </button>
                </div>
                {m.role === 'SPECIALIST_TEACHER' && <FollowedStudents member={m} students={students} establishmentId={id} />}
              </li>
            ))}
          </ul>
        </section>

        <section className={`${card} space-y-3`}>
          <h2 className="text-sm font-semibold text-foreground">Élèves</h2>
          <p className="text-xs text-muted-foreground">L’élève doit avoir créé son compte Akili ; on le retrouve par l’email du compte.</p>
          <div className="flex flex-wrap gap-2">
            <input value={studentEmail} onChange={(e) => setStudentEmail(e.target.value)} type="email" placeholder="Email du compte élève" aria-label="Email du compte élève" className={`${input} flex-1`} />
            <button
              type="button"
              disabled={!studentEmail.trim() || attach.isPending}
              onClick={() => attach.mutate(studentEmail.trim(), { ...notify, onSuccess: () => { notify.onSuccess(); setStudentEmail(''); } })}
              className="rounded-full bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              Rattacher
            </button>
          </div>
          {students.length === 0 && <p className="text-xs text-muted-foreground">Aucun élève rattaché.</p>}
          <ul className="divide-y divide-border">
            {students.map((s) => (
              <li key={s.userId} className="flex items-center gap-2 py-2">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm text-foreground">{s.firstName ?? 'Sans prénom'}</p>
                  <p className="truncate text-xs text-muted-foreground">
                    {s.gradeCode ?? 'Classe ?'} · {s.email ?? 'email inconnu'}
                  </p>
                </div>
                <span className="text-xs text-muted-foreground">{s.adaptationActive ? 'Adaptation : oui' : 'Adaptation : non'}</span>
                <button
                  type="button"
                  onClick={() => detach.mutate(s.userId, notify)}
                  aria-label={`Détacher ${s.firstName ?? 'l’élève'}`}
                  className="rounded-full p-1.5 text-muted-foreground hover:bg-secondary hover:text-destructive"
                >
                  <UserMinus className="h-4 w-4" />
                </button>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </AdminShell>
  );
};

export default AdminEstablishment;
