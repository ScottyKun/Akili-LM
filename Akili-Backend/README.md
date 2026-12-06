# Akili — backend (Spring Boot)

Backend métier d'Akili : **profils élève, gamification (XP), séances de révision, correction des quiz du Studio, gestion (admin)**.
Le chat, l'ingestion de documents et le podcast restent sur les Edge Functions Supabase (architecture hybride, cf. décisions Phase 1).

| | |
|---|---|
| Langage / framework | Java 21, Spring Boot 4.1 (Spring MVC, threads virtuels) |
| Auth | Supabase Auth — le backend **vérifie** le JWT, il ne gère aucun login |
| BD | Postgres du projet Supabase, schéma dédié `akili` |
| Migrations | Flyway (`src/main/resources/db/migration`) |
| Port | 8081 (le frontend Vite est sur 8080) |

## Démarrer en local

Prérequis : JDK 21, Docker, [Supabase CLI](https://supabase.com/docs/guides/cli) (ou `npx supabase`).

Dépôt : `Akili LM/` contient `Akili-Web/` (frontend + `supabase/`) et `Akili-Backend/` (ce projet) ; les workflows sont dans `Akili LM/.github/workflows/`.

```bash
# 1. Supabase local (Postgres sur 54322, Auth sur 54321) — depuis Akili-Web/ (dossier qui contient supabase/)
cd Akili-Web
npx supabase start            # ou `supabase start` si le CLI est installé

# 2. Config du backend
cd ../Akili-Backend
cp .env.example .env          # valeurs par défaut du CLI
# puis copier la clé « Publishable » de `npx supabase status` dans SUPABASE_PUBLISHABLE_KEY,
# et choisir un générateur (SESSION_GENERATOR) pour pouvoir lancer des séances

# 3. Lancer
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
```

Vérifier :

```bash
curl http://localhost:8081/actuator/health          # {"status":"UP"}
curl -i http://localhost:8081/api/me                # 401 sans token
```

Depuis le frontend connecté, `getMe()` (`src/lib/api-client.ts`) doit renvoyer l'id Supabase de l'élève.

Tests : `./mvnw verify`. Les tests d'intégration lancent un PostgreSQL dans Docker (Testcontainers, comme en CI). Sans Docker, ils peuvent pointer sur une base vide :
`AKILI_TEST_DB_URL=jdbc:postgresql://localhost:5432/akili_test AKILI_TEST_DB_USER=postgres AKILI_TEST_DB_PASSWORD=postgres ./mvnw verify`.

Pour générer des séances en local, voir `docs/generation-seances.md` : Ollama et un modèle open source suffisent.
Les quiz du Studio passent par l'Edge Function `generate-quiz` et le workflow n8n de l'équipe (même doc).

## Variables d'environnement

| Variable | Obligatoire | Rôle |
|---|---|---|
| `SUPABASE_URL` | oui | `https://<ref>.supabase.co` : émetteur attendu `<url>/auth/v1`, clés publiques sur `<url>/auth/v1/.well-known/jwks.json` |
| `SUPABASE_JWT_SECRET` | non | Secret legacy HS256. À renseigner tant que le projet signe ses tokens avec, vide si signing keys asymétriques uniquement |
| `SUPABASE_PUBLISHABLE_KEY` | pour séances et quiz | Clé **publique** (`sb_publishable_…`, ex-clé anon) : lecture des cours et des quiz de l'élève avec son token (RLS). Jamais la clé secrète |
| `DATASOURCE_URL` / `DATASOURCE_USERNAME` / `DATASOURCE_PASSWORD` | oui | Connexion Postgres (compte de service, voir ci-dessous) |
| `DATASOURCE_POOL_SIZE` | non (5) | Taille du pool Hikari |
| `SESSION_GENERATOR` | non (`none`) | Séances de révision : `none`, `openai-compatible` ou `n8n` (voir `docs/generation-seances.md`) |
| `SESSION_LLM_BASE_URL` / `SESSION_LLM_MODEL` / `SESSION_LLM_API_KEY` | si `openai-compatible` | ex. Ollama `http://localhost:11434/v1` + `qwen2.5:7b` |
| `SESSION_N8N_WEBHOOK_URL` / `SESSION_N8N_AUTH_HEADER` | si `n8n` | Webhook n8n et en-tête d'autorisation partagé |
| `SESSION_MAX_CONTENT_CHARS` / `SESSION_TIMEOUT` | non (12000 / 180s) | Taille max du cours envoyé au modèle, délai max |

Les anciens noms `QUIZ_*` restent lus si `SESSION_*` est absent.
| `AKILI_TIMEZONE` | non (`Europe/Paris`) | Découpage des journées (série, bonus du jour, limite quotidienne) |
| `CORS_ALLOWED_ORIGINS` | non (`http://localhost:8080`) | Origines du frontend, séparées par des virgules |
| `SERVER_PORT` | non (8081) | |

En local elles sont lues dans `Akili-Backend/.env` (format `KEY=valeur`, sans guillemets, jamais commité).

## Devenir administrateur

Les écrans `/admin` (tableau de bord, élèves inscrits, catalogue, barème XP, niveaux, documents juridiques) et les routes `/api/admin/**` demandent `admin` dans `app_metadata.roles`, une donnée que seul le serveur Supabase peut écrire. Dans le SQL Editor (Studio local : http://127.0.0.1:54323) :

```sql
update auth.users
set raw_app_meta_data = coalesce(raw_app_meta_data, '{}'::jsonb) || '{"roles": ["admin"]}'::jsonb
where email = 'ton-email@exemple.fr';
```

Puis se déconnecter et se reconnecter (le rôle est lu dans le token) : le compte arrive directement sur l'espace de gestion. Un admin est un **gestionnaire** : il n'a ni profil élève, ni cours, ni XP (les routes élève lui répondent 403).

## Projet Supabase hébergé

1. Un administrateur exécute **une fois** `docs/supabase-setup.sql` (rôle `akili_backend` + schéma `akili`).
2. Connexion via **Session pooler** (Dashboard › Connect) : utilisateur `akili_backend.<project-ref>`, port 5432, `?sslmode=require`.
3. `SUPABASE_JWT_SECRET` : Dashboard › Project Settings › JWT Keys (secret legacy), seulement si nécessaire.

Le schéma `akili` n'est pas exposé par l'API REST Supabase : le frontend n'y accède que par le backend.

## Architecture

```
com.akili.api
├── controllers        HTTP /api/** — validation, aucun métier, renvoie des DTO
├── services           métier + transactions
│   ├── dto            records XxxDTO / XxxRequestDTO
│   └── mappers        entité ↔ DTO (à la main)
├── data
│   ├── jpa            entités du schéma akili (catalogue, profils, accords, séances, tentatives, XP)
│   ├── repository     Spring Data JPA (utilisés seulement par les facades)
│   └── facades        accès aux données pour les services (not found → ApiException)
│   ├── gamification   barème (GameRule), calcul des XP, séries, niveaux (calculs purs)
│   ├── session        correction (AnswerChecker), génération (port SessionGenerator + n8n / OpenAI-compatible)
│   └── supabase       SupabaseDataClient : lecture public.notebooks/sources/quizzes/quiz_questions, écriture quiz_attempts (token de l'élève)
├── security           JWT Supabase, rôles, AuthenticatedUser
├── config             sécurité, CORS, JPA, MVC, properties
└── exception          ApiException + ErrorHandler (ProblemDetail)
```

Flux d'une requête : `Controller(AuthenticatedUser user)` → `Service.method(user.id(), dto)` → `Facade` → `Repository`.

### Conventions

- **Utilisateur courant** : déclarer un paramètre `AuthenticatedUser user` dans le controller. Les services reçoivent `UUID userId` explicitement, ils ne lisent jamais le contexte de sécurité.
- **Rattachement élève** : colonne `user_id uuid NOT NULL` = `auth.users.id`. Pas de clé étrangère vers `auth.*` (schéma Supabase).
- **Schéma** : toute table passe par une migration Flyway `V<n>__<description>.sql`. Une migration appliquée n'est jamais modifiée. `ddl-auto=validate` : Hibernate vérifie, ne crée rien.
- **Tables Supabase** (`public.*`) : jamais modifiées depuis le backend ; elles restent dans `supabase/migrations`.
- **Erreurs** : lever `ApiException` (`notFound`, `badRequest`, `conflict`, `forbidden`…). Réponse :
  ```json
  { "status": 404, "title": "Not Found", "detail": "Séance introuvable", "code": "not_found" }
  ```
  `code` est stable (pour le frontend), `detail` est lisible. Erreurs de validation : `code = validation_failed` + `errors: [{field, message}]`.
- **Rôles** : `ROLE_authenticated` pour tout utilisateur connecté ; rôles applicatifs éventuels lus dans `app_metadata.roles` (jamais `user_metadata`, modifiable par l'élève). Restreindre avec `@PreAuthorize("hasRole('...')")`.

## Choix techniques

- **Vérification JWT locale** (Spring Security resource server) plutôt qu'un appel à `GET /auth/v1/user` à chaque requête : pas de latence réseau, et les clés asymétriques permettent rotation/révocation sans redéploiement. Les deux formats Supabase sont acceptés (ES256/RS256 via JWKS, HS256 legacy si secret fourni). Contrôles : signature, `exp`, `iss`, `aud = authenticated`, `sub` = UUID. Les clés Ed25519 ne sont pas gérées par Spring Security : garder une clé ECC P-256 ou RSA côté Supabase.
- **Flyway** plutôt que Liquibase : SQL brut, comme `supabase/migrations`, et Flyway Community reste sous Apache 2.0 alors que Liquibase Community est passé sous FSL (licence non open source) depuis la 5.0.
- **Schéma dédié `akili`** : séparation nette des responsabilités avec l'équipe qui gère `public`, droits minimaux pour le compte de service, aucune exposition via PostgREST.

## Endpoints

Toutes les erreurs suivent le format ProblemDetail avec un `code` stable (voir Conventions).

| Méthode | Route | Accès | Rôle |
|---|---|---|---|
| GET | `/actuator/health` | public | sonde d'hébergement |
| GET | `/api/catalog` | public | classes (avec leur programme) et matières actives |
| GET | `/api/legal/documents` · `/{id}` | public | versions en vigueur, texte d'un document |
| GET | `/api/me` | élève | identité extraite du token |
| GET · PATCH | `/api/profiles/me` | élève | profil (créé au 1er appel), prénom / classe / matières |
| GET · POST | `/api/consents/me` · `/api/consents` | élève | accords donnés, accepter les versions en vigueur |
| GET | `/api/sessions?notebookId=` | élève | séances de révision (meilleur score, tentative en cours) |
| POST | `/api/sessions` | élève | générer une séance depuis un cours (`{notebookId, questionCount?}`) |
| GET · DELETE | `/api/sessions/{id}` | élève | détail, suppression |
| POST | `/api/sessions/{id}/attempts` | élève | démarrer ou reprendre une tentative (questions sans réponses) |
| GET | `/api/session-attempts/{id}` | élève | état d'une tentative |
| POST | `/api/session-attempts/{id}/answers` | élève | répondre (corrigé tout de suite, 3 essais) |
| POST | `/api/session-attempts/{id}/questions/{qid}/hint` · `/reveal` | élève | indice (coûte des XP), passer |
| POST | `/api/session-attempts/{id}/complete` · `/abandon` | élève | clôturer (corrections + XP + passage de niveau), abandonner |
| POST | `/api/quiz-results` | élève | quiz du Studio : recorrection depuis `public.quiz_questions`, XP, tentative écrite dans `public.quiz_attempts` |
| GET | `/api/progress/me` | élève | niveau, XP, série, 7 derniers jours, XP par matière, activité |
| GET · DELETE | `/api/me/export` · `/api/me/data` | élève | RGPD : export JSON, effacement des données backend |
| GET · POST · PUT · DELETE | `/api/admin/catalog/**` | admin | classes, matières, programme d'une classe |
| GET · PUT | `/api/admin/gamification/rules/{key}` · `/levels` | admin | barème XP et règles, grille des niveaux |
| POST | `/api/admin/gamification/xp-adjustments` | admin | correction manuelle d'XP (avec note) |
| GET · POST | `/api/admin/legal/documents` | admin | historique, publier une nouvelle version |
| GET | `/api/admin/stats` | admin | élèves inscrits, actifs sur 7 jours, séances et quiz terminés, répartition par classe |
| GET | `/api/admin/students?search=&grade=` · `/{userId}` | admin | élèves inscrits, fiche (matières, progression, accords) |

Décisions et justifications : `docs/decisions-phase3.md`. RGPD : `docs/rgpd-consentement.md`. Génération : `docs/generation-seances.md`.

## Image Docker

```bash
cd Akili-Backend
docker build -t akili-api .
docker run --env-file .env -p 8081:8081 akili-api
```
