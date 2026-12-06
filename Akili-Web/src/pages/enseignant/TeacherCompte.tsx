import { LogOut } from 'lucide-react';
import { TeacherShell } from '@/components/layout/AppShell';
import { useAuth } from '@/contexts/AuthContext';
import { useTeacherAccount } from '@/hooks/api/useTeacher';

/** Compte de l'enseignant spécialisé : identité, établissements, déconnexion. */
const TeacherCompte = () => {
  const { user, signOut } = useAuth();
  const { data: account } = useTeacherAccount();
  return (
    <TeacherShell>
      <h1 className="mb-4 text-xl font-semibold text-foreground">Compte</h1>
      <section className="space-y-2 rounded-3xl border border-border bg-card p-5">
        {account?.displayName && <p className="font-semibold text-foreground">{account.displayName}</p>}
        <p className="text-sm text-foreground">{user?.email}</p>
        {account && account.establishments.length > 0 && (
          <p className="text-xs text-muted-foreground">Enseignant spécialisé · {account.establishments.join(', ')}</p>
        )}
        <p className="text-xs text-muted-foreground">
          Les besoins que tu saisis ne sont visibles que par les enseignants spécialisés qui suivent l’élève. L’élève, sa
          classe et l’administration ne les voient pas.
        </p>
      </section>
      <button
        type="button"
        onClick={signOut}
        className="mt-5 flex w-full items-center justify-center gap-2 rounded-full border border-border px-4 py-3 text-sm font-medium text-foreground"
      >
        <LogOut className="h-4 w-4" /> Se déconnecter
      </button>
    </TeacherShell>
  );
};

export default TeacherCompte;
