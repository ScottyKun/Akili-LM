// Généré à l'origine par Lovable/InsightsLM ; modifié pour le mode démo local d'Akili.
import { createClient } from '@supabase/supabase-js';
import type { Database } from './types';
import { isDemoMode } from '@/lib/demo';

// En mode démo, pas de .env : on crée un client inerte (aucune session, donc aucun appel réseau
// au démarrage) pour que les modules qui l'importent ne plantent pas. L'auth démo est gérée
// dans AuthContext ; les écrans hérités (Notebook, Quiz) n'y fonctionnent pas.
const SUPABASE_URL = isDemoMode ? 'http://demo.invalid' : import.meta.env.VITE_SUPABASE_URL;
const SUPABASE_PUBLISHABLE_KEY = isDemoMode ? 'demo' : import.meta.env.VITE_SUPABASE_ANON_KEY;

// Import the supabase client like this:
// import { supabase } from "@/integrations/supabase/client";

export const supabase = createClient<Database>(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY);
