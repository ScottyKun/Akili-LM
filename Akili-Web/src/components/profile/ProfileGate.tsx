import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import {
  AlertDialog,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { errorMessage } from '@/lib/error-message';
import { useCatalog } from '@/hooks/api/useCatalog';
import { useProfile, useUpdateProfile } from '@/hooks/api/useProfile';
import { legalTypeLabel, useAcceptConsents } from '@/hooks/api/useLegal';

const inputClass =
  'w-full rounded-2xl border border-border bg-card px-4 py-3 text-sm text-foreground outline-none focus:ring-2 focus:ring-ring';

/**
 * Étapes bloquantes après connexion :
 * 1. prénom ou classe manquants (anciens comptes, inscription incomplète) ;
 * 2. documents juridiques en vigueur pas encore acceptés (nouvelle version publiée, compte antérieur au suivi).
 */
const ProfileGate = () => {
  const { data: profile } = useProfile();
  const { data: catalog } = useCatalog();
  const update = useUpdateProfile();
  const accept = useAcceptConsents();

  const [firstName, setFirstName] = useState('');
  const [gradeCode, setGradeCode] = useState('');
  const [guardian, setGuardian] = useState(false);

  useEffect(() => {
    if (profile) {
      setFirstName(profile.firstName ?? '');
      setGradeCode(profile.grade?.code ?? '');
    }
  }, [profile]);

  if (!profile) return null;

  if (profile.onboardingRequired) {
    const save = () =>
      update.mutate(
        { firstName: firstName.trim(), gradeCode },
        { onError: (e) => toast.error(errorMessage(e)) },
      );
    return (
      <AlertDialog open>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Faisons connaissance</AlertDialogTitle>
            <AlertDialogDescription>AKILI adapte les questions à ta classe.</AlertDialogDescription>
          </AlertDialogHeader>
          <div className="space-y-3">
            <input
              value={firstName}
              onChange={(e) => setFirstName(e.target.value)}
              placeholder="Ton prénom"
              aria-label="Ton prénom"
              className={inputClass}
            />
            <select value={gradeCode} onChange={(e) => setGradeCode(e.target.value)} aria-label="Ta classe" className={inputClass}>
              <option value="" disabled>
                Ta classe…
              </option>
              {catalog?.grades.map((g) => (
                <option key={g.code} value={g.code}>
                  {g.code}
                </option>
              ))}
            </select>
            <button
              type="button"
              disabled={!firstName.trim() || !gradeCode || update.isPending}
              onClick={save}
              className="w-full rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground disabled:opacity-50"
            >
              C’est parti
            </button>
          </div>
        </AlertDialogContent>
      </AlertDialog>
    );
  }

  if (profile.pendingConsents.length > 0) {
    const needsGuardian = profile.pendingConsents.some((d) => d.type === 'PARENTAL_CONSENT');
    const submit = () =>
      accept.mutate(
        profile.pendingConsents.map((d) => d.id),
        { onError: (e) => toast.error(errorMessage(e)) },
      );
    return (
      <AlertDialog open>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Un parent doit valider</AlertDialogTitle>
            <AlertDialogDescription>
              Ces documents ont été mis à jour ou n’ont pas encore été acceptés pour ce compte.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <ul className="space-y-2 text-sm">
            {profile.pendingConsents.map((doc) => (
              <li key={doc.id}>
                <Link to={`/legal/${doc.id}`} className="text-primary underline">
                  {legalTypeLabel[doc.type]}
                </Link>{' '}
                <span className="text-muted-foreground">(version {doc.version})</span>
              </li>
            ))}
          </ul>
          <label className="flex items-start gap-3 text-sm text-foreground">
            <input
              type="checkbox"
              checked={guardian}
              onChange={(e) => setGuardian(e.target.checked)}
              className="mt-0.5 h-5 w-5 shrink-0 accent-primary"
            />
            {needsGuardian
              ? 'Je suis le parent ou tuteur légal, j’ai lu ces documents et j’autorise mon enfant à utiliser AKILI.'
              : 'Je suis le parent ou tuteur légal et j’accepte ces documents.'}
          </label>
          <button
            type="button"
            disabled={!guardian || accept.isPending}
            onClick={submit}
            className="w-full rounded-full bg-primary px-6 py-3 text-sm font-semibold text-primary-foreground disabled:opacity-50"
          >
            Valider
          </button>
        </AlertDialogContent>
      </AlertDialog>
    );
  }

  return null;
};

export default ProfileGate;
