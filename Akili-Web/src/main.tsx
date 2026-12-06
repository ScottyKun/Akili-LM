import { createRoot } from 'react-dom/client'
import './index.css'
// Polices de lecture hébergées avec l'application (pas d'appel à Google Fonts depuis le navigateur d'un mineur).
import '@fontsource/andika/latin-400.css'
import '@fontsource/andika/latin-700.css'
import '@fontsource/lexend/latin-400.css'
import '@fontsource/lexend/latin-600.css'
import '@fontsource/opendyslexic/latin-400.css'
import '@fontsource/opendyslexic/latin-700.css'
// Rendu des formules (fractions…), hébergé avec l'application.
import 'katex/dist/katex.min.css'
import { isDemoMode } from './lib/demo'

const rootElement = document.getElementById('root')

if (!rootElement) {
  throw new Error('Root element not found')
}

const root = createRoot(rootElement)

const renderStartupMessage = (title: string, message: string) => {
  root.render(
    <main className="flex min-h-screen items-center justify-center bg-background px-6 text-foreground">
      <section className="w-full max-w-lg space-y-4 rounded-lg border bg-card p-8 shadow-sm">
        <h1 className="text-xl font-semibold">{title}</h1>
        <p>{message}</p>
      </section>
    </main>,
  )
}

// En mode démo (npm run dev:demo), l'appli tourne sans Supabase : pas de contrôle de config.
const missingSupabaseConfig =
  !isDemoMode && (!import.meta.env.VITE_SUPABASE_URL || !import.meta.env.VITE_SUPABASE_ANON_KEY)

if (missingSupabaseConfig) {
  renderStartupMessage(
    'Configuration Supabase manquante',
    'Renseignez VITE_SUPABASE_URL et VITE_SUPABASE_ANON_KEY dans le fichier .env, puis redémarrez npm run dev.',
  )
} else {
  import('./App.tsx')
    .then(({ default: App }) => root.render(<App />))
    .catch((error: unknown) => {
      console.error('Erreur au chargement de l’application :', error)
      renderStartupMessage(
        'Impossible de démarrer l’application',
        'Une erreur inattendue est survenue. Recharge la page ; si le problème continue, préviens l’équipe AKILI.',
      )
    })
}
