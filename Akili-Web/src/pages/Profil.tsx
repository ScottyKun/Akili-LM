import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, LogOut, Trash2 } from 'lucide-react';
import { toast } from 'sonner';
import { useQueryClient } from '@tanstack/react-query';
import AppShell from '@/components/layout/AppShell';
import SubjectPicker from '@/components/profile/SubjectPicker';
import ReadingSettingsPanel from '@/components/reading/ReadingSettingsPanel';
import { ErrorBlock, LoadingBlock } from '@/components/common/QueryState';
import { errorMessage } from '@/lib/error-message';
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
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api-client';
import { curriculumOf, useCatalog } from '@/hooks/api/useCatalog';
import { useProfile, useUpdateProfile } from '@/hooks/api/useProfile';
import { legalTypeLabel, useMyConsents } from '@/hooks/api/useLegal';

const inputClass =
  'w-full rounded-2xl border border-border bg-card px-4 py-3 text-sm text-foreground outline-none focus:ring-2 focus:ring-ring';

const Section = ({ title, children }: { title: string; children: React.ReactNode }) => (
  <section className="space-y-4 rounded-3xl bg-muted p-5">
    <h2 className="text-base font-bold text-foreground">{title}</h2>
    {children}
  </section>
);

const Profil = () => {
  const { user, signOut } = useAuth();
  const queryClient = useQueryClient();
  const { data: profile, isLoading, error, refetch } = useProfile();
  const { data: catalog } = useCatalog();
  const { data: consents } = useMyConsents();
  const update = useUpdateProfile();

  const [firstName, setFirstName] = useState('');
  const [gradeCode, setGradeCode] = useState('');
  const [subjectCodes, setSubjectCodes] = useState<string[]>([]);

  useEffect(() => {
    if (profile) {
      setFirstName(profile.firstName ?? '');
      setGradeCode(profile.grade?.code ?? '');
      setSubjectCodes(profile.subjects.map((s) => s.code));
    }
  }, [profile]);

  if (isLoading) return <AppShell><LoadingBlock /></AppShell>;
  if (error || !profile) return <AppShell><ErrorBlock error={error} onRetry={() => refetch()} /></AppShell>;

  const offered = curriculumOf(catalog, gradeCode);
  const gradeChanged = gradeCode !== (profile.grade?.code ?? '');

  const changeGrade = (code: string) => {
    setGradeCode(code);
    setSubjectCodes(curriculumOf(catalog, code).filter((o) => o.defaultSelected).map((o) => o.subject.code));
  };

  const save = () =>
    update.mutate(
      { firstName: firstName.trim(), gradeCode: gradeCode || undefined, subjectCodes },
      {
        onSuccess: () => toast.success('Profil enregistré'),
        onError: (e) => toast.error(errorMessage(e)),
      },
    );

  const exportData = async () => {
    try {
      const data = await api.get<unknown>('/api/me/export');
      const url = URL.createObjectURL(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }));
      const link = document.createElement('a');
      link.href = url;
      link.download = 'akili-mes-donnees.json';
      link.click();
      URL.revokeObjectURL(url);
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  const deleteData = async () => {
    try {
      await api.delete('/api/me/data');
      await queryClient.invalidateQueries();
      toast.success('Tes données de révision ont été supprimées');
    } catch (e) {
      toast.error(errorMessage(e));
    }
  };

  return (
    <AppShell title="AKILI">
      <div className="space-y-5">
        <h1 className="text-xl font-semibold text-foreground">Profil</h1>

        <Section title="Toi">
          <label className="block space-y-1.5">
            <span className="text-sm font-semibold text-foreground">Prénom</span>
            <input value={firstName} onChange={(e) => setFirstName(e.target.value)} className={inputClass} />
          </label>
          <label className="block space-y-1.5">
            <span className="text-sm font-semibold text-foreground">Classe</span>
            <select value={gradeCode} onChange={(e) => changeGrade(e.target.value)} className={inputClass}>
              <option value="" disabled>
                Choisis ta classe…
              </option>
              {catalog?.grades.map((g) => (
                <option key={g.code} value={g.code}>
                  {g.code}
                </option>
              ))}
            </select>
          </label>
        </Section>

        {offered.length > 0 && (
          <Section title="Mes matières">
            {gradeChanged && (
              <p className="text-xs text-muted-foreground">Nouvelle classe : les matières par défaut ont été cochées.</p>
            )}
            <SubjectPicker offered={offered} selected={subjectCodes} onChange={setSubjectCodes} />
          </Section>
        )}

        <button
          type="button"
          onClick={save}
          disabled={update.isPending || !firstName.trim() || subjectCodes.length === 0}
          className="w-full rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground disabled:opacity-50"
        >
          {update.isPending ? 'Enregistrement…' : 'Enregistrer'}
        </button>

        <Section title="Mes réglages de lecture">
          <ReadingSettingsPanel />
        </Section>

        <Section title="Compte et données">
          <p className="text-sm text-muted-foreground">Compte parent : {user?.email}</p>
          {consents && consents.length > 0 && (
            <ul className="space-y-1 text-sm">
              {consents.map((c) => (
                <li key={c.document.id}>
                  <Link to={`/legal/${c.document.id}`} className="text-primary underline">
                    {legalTypeLabel[c.document.type]}
                  </Link>{' '}
                  <span className="text-muted-foreground">
                    v{c.document.version}, accepté le {new Date(c.acceptedAt).toLocaleDateString('fr-FR')}
                  </span>
                </li>
              ))}
            </ul>
          )}
          <div className="grid gap-2">
            <button
              type="button"
              onClick={exportData}
              className="flex items-center justify-center gap-2 rounded-full bg-card px-4 py-2.5 text-sm font-medium text-foreground"
            >
              <Download className="h-4 w-4" /> Télécharger mes données
            </button>
            <AlertDialog>
              <AlertDialogTrigger asChild>
                <button
                  type="button"
                  className="flex items-center justify-center gap-2 rounded-full bg-card px-4 py-2.5 text-sm font-medium text-red-600"
                >
                  <Trash2 className="h-4 w-4" /> Supprimer mes données de révision
                </button>
              </AlertDialogTrigger>
              <AlertDialogContent>
                <AlertDialogHeader>
                  <AlertDialogTitle>Tout effacer ?</AlertDialogTitle>
                  <AlertDialogDescription>
                    Profil, séances, quiz, points XP et accords enregistrés seront supprimés définitivement. Tes cours
                    importés et ton compte de connexion restent en place.
                  </AlertDialogDescription>
                </AlertDialogHeader>
                <AlertDialogFooter>
                  <AlertDialogCancel>Annuler</AlertDialogCancel>
                  <AlertDialogAction onClick={deleteData} className="bg-red-600 hover:bg-red-700">
                    Supprimer
                  </AlertDialogAction>
                </AlertDialogFooter>
              </AlertDialogContent>
            </AlertDialog>
          </div>
        </Section>

        <button
          type="button"
          onClick={signOut}
          className="flex w-full items-center justify-center gap-2 rounded-full border border-border px-4 py-3 text-sm font-medium text-foreground"
        >
          <LogOut className="h-4 w-4" /> Se déconnecter
        </button>
      </div>
    </AppShell>
  );
};

export default Profil;
