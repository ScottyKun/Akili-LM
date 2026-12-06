import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { toast } from 'sonner';
import { supabase } from '@/integrations/supabase/client';
import { useAuth } from '@/contexts/AuthContext';
import { cn } from '@/lib/utils';
import { useCatalog } from '@/hooks/api/useCatalog';
import { legalTypeLabel, useLegalDocuments } from '@/hooks/api/useLegal';

type Mode = 'signin' | 'signup';

const MIN_PASSWORD = 8;

const inputClass =
  'w-full rounded-2xl border border-border bg-card px-4 py-3 text-sm text-foreground outline-none placeholder:text-muted-foreground focus:ring-2 focus:ring-ring';

const Field = ({ id, label, children }: { id: string; label: string; children: React.ReactNode }) => (
  <div className="space-y-1.5">
    <label htmlFor={id} className="text-sm font-semibold text-foreground">
      {label}
    </label>
    {children}
  </div>
);

const Section = ({ title, children }: { title: string; children: React.ReactNode }) => (
  <section className="space-y-4 rounded-3xl bg-muted p-5">
    <h2 className="text-base font-bold text-foreground">{title}</h2>
    {children}
  </section>
);

/** Messages de Supabase Auth (en anglais) → texte pour le parent. Jamais de message brut à l'écran. */
const authErrors: [RegExp, string][] = [
  [/invalid login credentials/i, 'Email ou mot de passe incorrect.'],
  [/email not confirmed/i, 'Confirme d’abord l’adresse email (lien reçu par mail).'],
  [/already registered|already been registered|user already exists/i, 'Un compte existe déjà avec cet email.'],
  [/password should be at least|password.*(short|weak)|weak password/i, 'Mot de passe trop faible : choisis-en un plus long.'],
  [/rate limit|too many requests|security purposes/i, 'Trop de tentatives. Attends quelques minutes avant de réessayer.'],
  [/invalid.*email|unable to validate email|email address .* is invalid/i, 'Adresse email invalide.'],
  [/signups? not allowed|signup.*disabled/i, 'Les inscriptions sont fermées pour le moment.'],
  [/failed to fetch|network|fetch/i, 'Impossible de joindre le serveur. Vérifie ta connexion.'],
];

const translateError = (message: string) =>
  authErrors.find(([pattern]) => pattern.test(message))?.[1] ?? 'La connexion a échoué. Réessaie dans un instant.';

/**
 * Brouillon d'inscription conservé le temps de l'onglet : consulter un document juridique (même onglet,
 * flèche retour) ne fait pas perdre la saisie. Le mot de passe n'est jamais stocké.
 */
const DRAFT_KEY = 'akili-signup-draft';

interface SignupDraft {
  mode: Mode;
  firstName: string;
  grade: string;
  email: string;
  guardianConsent: boolean;
  termsAccepted: boolean;
}

const loadDraft = (): Partial<SignupDraft> => {
  try {
    return JSON.parse(window.sessionStorage.getItem(DRAFT_KEY) ?? '{}') as Partial<SignupDraft>;
  } catch {
    return {};
  }
};

const saveDraft = (draft: SignupDraft) => {
  try {
    window.sessionStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
  } catch {
    // stockage indisponible (navigation privée stricte) : on perd seulement le confort du brouillon
  }
};

const clearDraft = () => {
  try {
    window.sessionStorage.removeItem(DRAFT_KEY);
  } catch {
    // stockage indisponible : rien à effacer
  }
};

const AuthForm = () => {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  const [draft] = useState(loadDraft);
  const [mode, setMode] = useState<Mode>(draft.mode ?? 'signin');
  const [loading, setLoading] = useState(false);

  // Classes et documents juridiques servis par le backend (catalogue et versions en vigueur).
  const { data: catalog } = useCatalog();
  const { data: legalDocuments = [], isError: legalUnavailable } = useLegalDocuments();
  const grades = catalog?.grades ?? [];

  const [firstName, setFirstName] = useState(draft.firstName ?? '');
  const [grade, setGrade] = useState(draft.grade ?? '');
  const [email, setEmail] = useState(draft.email ?? '');
  const [password, setPassword] = useState('');
  const [guardianConsent, setGuardianConsent] = useState(draft.guardianConsent ?? false);
  const [termsAccepted, setTermsAccepted] = useState(draft.termsAccepted ?? false);

  useEffect(() => {
    saveDraft({ mode, firstName, grade, email, guardianConsent, termsAccepted });
  }, [mode, firstName, grade, email, guardianConsent, termsAccepted]);

  useEffect(() => {
    if (isAuthenticated) navigate('/', { replace: true });
  }, [isAuthenticated, navigate]);

  const switchMode = (next: Mode) => {
    setMode(next);
    setPassword('');
  };

  const canSignUp =
    firstName.trim().length > 0 &&
    grade.length > 0 &&
    email.trim().length > 0 &&
    password.length >= MIN_PASSWORD &&
    guardianConsent &&
    termsAccepted &&
    legalDocuments.length > 0;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'signup' && !canSignUp) return;
    setLoading(true);
    try {
      if (mode === 'signup') {
        // L'inscription précède toute session (email du parent à confirmer) : prénom, classe et versions des
        // documents acceptés partent dans user_metadata. Le backend crée le profil et enregistre la preuve
        // d'accord (document, version, date) au premier appel.
        const { error } = await supabase.auth.signUp({
          email: email.trim(),
          password,
          options: {
            data: {
              first_name: firstName.trim(),
              grade,
              consent_document_ids: legalDocuments.map((d) => d.id),
            },
          },
        });
        if (error) throw error;
        clearDraft();
        setGuardianConsent(false);
        setTermsAccepted(false);
        toast.success('Compte créé !', {
          description: 'Un email de confirmation a été envoyé à l’adresse du parent.',
        });
        switchMode('signin');
      } else {
        const { error } = await supabase.auth.signInWithPassword({ email: email.trim(), password });
        if (error) throw error;
      }
    } catch (error) {
      const raw = (error as { message?: unknown } | null)?.message;
      const message = typeof raw === 'string' && raw ? raw : 'Une erreur est survenue';
      toast.error(translateError(message));
    } finally {
      setLoading(false);
    }
  };

  const legalLink = (type: 'TERMS' | 'PRIVACY') => {
    const doc = legalDocuments.find((d) => d.type === type);
    const label = type === 'TERMS' ? 'conditions d’utilisation' : 'politique de confidentialité';
    return doc ? (
      <Link to={`/legal/${doc.id}`} className="text-primary underline">
        {label}
      </Link>
    ) : (
      <span className="text-primary">{label}</span>
    );
  };

  return (
    <form onSubmit={handleSubmit} className="w-full space-y-5">
      <div className="flex items-center gap-3">
        {mode === 'signup' && (
          <button
            type="button"
            onClick={() => switchMode('signin')}
            aria-label="Retour à la connexion"
            className="flex h-10 w-10 items-center justify-center rounded-full bg-card shadow-sm"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
        )}
        <span className="font-serif text-2xl tracking-[0.2em] text-brand">AKILI</span>
      </div>

      <div>
        <h1 className="text-3xl font-bold text-foreground">
          {mode === 'signup' ? 'Crée ton compte' : 'Content de te revoir'}
        </h1>
        <p className="mt-1 text-sm text-muted-foreground">
          {mode === 'signup'
            ? 'Quelques infos et AKILI est prêt à t’aider à réviser.'
            : 'Connecte-toi pour reprendre tes révisions.'}
        </p>
      </div>

      {mode === 'signup' ? (
        <>
          <Section title="Toi">
            <Field id="firstName" label="Ton prénom">
              <input
                id="firstName"
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                placeholder="Mathéo"
                autoComplete="given-name"
                required
                className={inputClass}
              />
            </Field>
            <Field id="grade" label="Ta classe">
              <select id="grade" value={grade} onChange={(e) => setGrade(e.target.value)} className={inputClass}>
                <option value="" disabled>
                  {grades.length ? 'Choisis ta classe…' : 'Chargement…'}
                </option>
                {grades.map((g) => (
                  <option key={g.code} value={g.code}>
                    {g.code}
                  </option>
                ))}
              </select>
            </Field>
          </Section>

          <Section title="Ton parent ou tuteur">
            <Field id="email" label="Adresse email">
              <input
                id="email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="parent@exemple.fr"
                autoComplete="email"
                required
                className={inputClass}
              />
            </Field>
            <Field id="password" label="Mot de passe">
              <input
                id="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={`${MIN_PASSWORD} caractères minimum`}
                autoComplete="new-password"
                minLength={MIN_PASSWORD}
                required
                className={inputClass}
              />
            </Field>
          </Section>

          <div className="space-y-3 px-1">
            <label className="flex items-start gap-3 text-sm text-foreground">
              <input
                type="checkbox"
                checked={guardianConsent}
                onChange={(e) => setGuardianConsent(e.target.checked)}
                className="mt-0.5 h-5 w-5 shrink-0 accent-primary"
              />
              <span>
                Je suis le parent ou tuteur légal et j’autorise mon enfant à utiliser AKILI (
                {(() => {
                  const doc = legalDocuments.find((d) => d.type === 'PARENTAL_CONSENT');
                  return doc ? (
                    <Link to={`/legal/${doc.id}`} className="text-primary underline">
                      {legalTypeLabel.PARENTAL_CONSENT.toLowerCase()}
                    </Link>
                  ) : (
                    legalTypeLabel.PARENTAL_CONSENT.toLowerCase()
                  );
                })()}
                ).
              </span>
            </label>
            <label className="flex items-start gap-3 text-sm text-foreground">
              <input
                type="checkbox"
                checked={termsAccepted}
                onChange={(e) => setTermsAccepted(e.target.checked)}
                className="mt-0.5 h-5 w-5 shrink-0 accent-primary"
              />
              <span>
                J’accepte les {legalLink('TERMS')} et la {legalLink('PRIVACY')}.
              </span>
            </label>
            {legalUnavailable && (
              <p className="text-xs text-red-600">Documents indisponibles : le serveur AKILI ne répond pas, réessaie plus tard.</p>
            )}
          </div>
        </>
      ) : (
        <Section title="Compte parent">
          <Field id="email" label="Adresse email">
            <input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="parent@exemple.fr"
              autoComplete="email"
              required
              className={inputClass}
            />
          </Field>
          <Field id="password" label="Mot de passe">
            <input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
              className={inputClass}
            />
          </Field>
        </Section>
      )}

      <button
        type="submit"
        disabled={loading || (mode === 'signup' && !canSignUp)}
        className={cn(
          'w-full rounded-full bg-primary px-6 py-4 text-base font-semibold text-primary-foreground transition-opacity',
          'disabled:opacity-50'
        )}
      >
        {loading ? 'Un instant…' : mode === 'signup' ? 'Créer mon compte' : 'Se connecter'}
      </button>

      <p className="text-center text-sm text-foreground">
        {mode === 'signup' ? 'Déjà un compte ?' : 'Pas encore de compte ?'}{' '}
        <button
          type="button"
          onClick={() => switchMode(mode === 'signup' ? 'signin' : 'signup')}
          className="font-medium text-primary underline"
        >
          {mode === 'signup' ? 'Se connecter' : 'Crée ton compte'}
        </button>
      </p>
    </form>
  );
};

export default AuthForm;
