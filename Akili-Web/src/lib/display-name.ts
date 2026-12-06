import type { User } from '@supabase/supabase-js';
import type { Profile } from '@/lib/api/types';

const capitalize = (value: string) => value.charAt(0).toUpperCase() + value.slice(1);

/**
 * Prénom à afficher : celui du profil élève (backend), sinon celui saisi à l'inscription
 * (user_metadata, le temps que le profil se charge), sinon la partie avant le @ de l'email.
 */
export const getFirstName = (
  profile: Pick<Profile, 'firstName'> | null | undefined,
  user?: Pick<User, 'email' | 'user_metadata'> | null,
) => {
  const fromMetadata = user?.user_metadata?.first_name;
  const raw =
    profile?.firstName?.trim() ||
    (typeof fromMetadata === 'string' && fromMetadata.trim() ? fromMetadata.trim() : undefined) ||
    user?.email?.split('@')[0];
  return raw ? capitalize(raw) : '';
};
