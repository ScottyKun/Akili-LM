import type { Session, User } from '@supabase/supabase-js';

/**
 * Mode démo local : permet de parcourir l'UI sans projet Supabase (pas de .env).
 * Activé UNIQUEMENT si VITE_DEMO_MODE vaut exactement "true" — jamais en production.
 * Aucune donnée n'est envoyée nulle part : l'utilisateur démo vit dans le localStorage du navigateur.
 */
export const isDemoMode = import.meta.env.VITE_DEMO_MODE === 'true';

const STORAGE_KEY = 'akili-demo-user';

interface DemoProfile {
  email: string;
  first_name?: string;
  grade?: string;
}

const toUser = (profile: DemoProfile): User =>
  ({
    id: 'demo-user',
    email: profile.email,
    aud: 'authenticated',
    app_metadata: {},
    user_metadata: { first_name: profile.first_name, grade: profile.grade },
    created_at: new Date(0).toISOString(),
  }) as User;

const toSession = (user: User): Session =>
  ({
    access_token: 'demo',
    refresh_token: 'demo',
    expires_in: 3600,
    token_type: 'bearer',
    user,
  }) as Session;

export const loadDemoSession = (): Session | null => {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    return toSession(toUser(JSON.parse(raw) as DemoProfile));
  } catch {
    return null;
  }
};

export const saveDemoSession = (profile: DemoProfile): Session => {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(profile));
  } catch {
    // Stockage indisponible (navigation privée…) : la session démo ne survivra pas au rechargement.
  }
  return toSession(toUser(profile));
};

export const clearDemoSession = () => {
  try {
    window.localStorage.removeItem(STORAGE_KEY);
  } catch {
    // rien à faire
  }
};
