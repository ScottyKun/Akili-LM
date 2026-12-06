import React from 'react';
import { Loader2 } from 'lucide-react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '@/contexts/AuthContext';
import { useProfile } from '@/hooks/api/useProfile';
import { isAdminUser, isSpecialistTeacher, isStudent } from '@/lib/roles';

interface ProtectedRouteProps {
  children: React.ReactNode;
  fallback: React.ReactNode;
  /**
   * `student` : espace élève (un admin est renvoyé vers /admin, un enseignant vers /enseignant) ;
   * `admin` : gestion (rôle lu dans le JWT) ;
   * `teacher` : espace enseignant spécialisé (rôle renvoyé par le backend avec le profil).
   */
  role?: 'student' | 'admin' | 'teacher';
}

const Loading = () => (
  <div className="flex min-h-screen flex-col items-center justify-center gap-3 bg-background text-sm text-muted-foreground">
    <Loader2 className="h-6 w-6 animate-spin" />
    Chargement…
  </div>
);

const ProtectedRoute = ({ children, fallback, role = 'student' }: ProtectedRouteProps) => {
  const { isAuthenticated, loading, user, signOut } = useAuth();
  const admin = isAdminUser(user);
  const { data: profile, isLoading: profileLoading, isError } = useProfile();

  if (loading) return <Loading />;
  if (!isAuthenticated) return <>{fallback}</>;

  if (admin) return role === 'admin' ? <>{children}</> : <Navigate to="/admin" replace />;
  if (role === 'admin') return <Navigate to="/" replace />;

  // Les rôles d'établissement viennent du backend : on attend le profil avant de choisir l'espace.
  if (profileLoading) return <Loading />;
  if (isError) return role === 'student' ? <>{children}</> : <Navigate to="/" replace />;

  const teacher = isSpecialistTeacher(profile);
  if (role === 'teacher') return teacher ? <>{children}</> : <Navigate to="/" replace />;
  if (teacher) return <Navigate to="/enseignant" replace />;
  if (!isStudent(profile)) {
    // Gestionnaire d'établissement sans autre rôle : son espace n'existe pas encore.
    return (
      <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-background px-6 text-center">
        <p className="max-w-sm text-sm text-foreground">
          Ton compte est rattaché à un établissement. L’espace de gestion de l’établissement arrive bientôt.
        </p>
        <button type="button" onClick={signOut} className="rounded-full border border-border px-4 py-2 text-sm">
          Se déconnecter
        </button>
      </div>
    );
  }
  return <>{children}</>;
};

export default ProtectedRoute;
