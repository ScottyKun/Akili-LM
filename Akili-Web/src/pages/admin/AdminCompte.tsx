import { LogOut } from 'lucide-react';
import { AdminShell } from '@/components/layout/AppShell';
import { useAuth } from '@/contexts/AuthContext';

/** Compte du gestionnaire : identité et déconnexion (pas de profil élève). */
const AdminCompte = () => {
  const { user, signOut } = useAuth();
  return (
    <AdminShell>
      <h1 className="mb-4 text-xl font-semibold text-foreground">Compte</h1>
      <section className="space-y-2 rounded-3xl border border-border bg-card p-5">
        <p className="text-sm text-foreground">{user?.email}</p>
        <p className="text-xs text-muted-foreground">
          Compte gestionnaire : accès au catalogue, aux réglages et à la liste des élèves. Le rôle se donne dans Supabase
          (app_metadata.roles = ["admin"]).
        </p>
      </section>
      <button
        type="button"
        onClick={signOut}
        className="mt-5 flex w-full items-center justify-center gap-2 rounded-full border border-border px-4 py-3 text-sm font-medium text-foreground"
      >
        <LogOut className="h-4 w-4" /> Se déconnecter
      </button>
    </AdminShell>
  );
};

export default AdminCompte;
