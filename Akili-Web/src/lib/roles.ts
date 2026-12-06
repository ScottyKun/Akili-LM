import type { User } from '@supabase/supabase-js';
import type { AccountRole, Profile } from '@/lib/api/types';

/**
 * Rôle lu dans `app_metadata.roles` du compte Supabase (modifiable uniquement côté serveur, comme le vérifie
 * le backend). L'admin est un gestionnaire : il n'a pas d'espace élève.
 */
export const isAdminUser = (user: User | null | undefined) => {
  const roles = (user?.app_metadata as { roles?: unknown } | undefined)?.roles;
  return Array.isArray(roles) && roles.includes('admin');
};

/**
 * Espaces du compte, renvoyés par le backend avec le profil. Les rôles d'établissement (enseignant spécialisé,
 * gestionnaire d'établissement) sont stockés en base, pas dans le JWT.
 */
export const profileRoles = (profile: Profile | undefined): AccountRole[] => profile?.roles ?? ['student'];

export const isSpecialistTeacher = (profile: Profile | undefined) => profileRoles(profile).includes('specialist_teacher');

export const isStudent = (profile: Profile | undefined) => profileRoles(profile).includes('student');
