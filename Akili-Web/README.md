# Akili

Akili est une web app éducative (IA de révision pour collégiens/lycéens). 

## Mode démo (sans Supabase)

```bash
npm run dev:demo
```

Lance l'appli avec une connexion simulée (`.env.demo`, `VITE_DEMO_MODE=true`) : n'importe quel email / mot de passe fonctionne, l'inscription connecte directement, rien n'est envoyé nulle part (l'utilisateur démo reste dans le localStorage du navigateur). Un bandeau « Mode démo » reste affiché. Les écrans hérités Notebook/Quiz ne fonctionnent pas dans ce mode.
