# Phase 3 — décisions et justifications

Chaque choix est pris du point de vue de deux utilisateurs : l'élève (et son parent) qui utilise AKILI, et le développeur qui le maintient.

## 1. Catalogue pédagogique configurable

**Décision** : classes, matières et programme de chaque classe sont en base (`akili.grades`, `akili.subjects`, `akili.grade_subjects`), servis par `GET /api/catalog` et éditables par `/api/admin/catalog/**` et l'écran **Administration**.

- **Élève** : il ne voit que les matières de *sa* classe (pas de technologie en Terminale, pas de LV2 en 6e). Les spécialités de 1re/Terminale sont proposées mais **non cochées** (`default_selected = false`) : il choisit les siennes.
- **Dev / équipe pédagogique** : une réforme, une nouvelle option, une couleur à changer ne demandent plus de redéploiement.
- **Programme par classe** plutôt qu'une liste unique : c'est la seule façon de gérer correctement collège + lycée + spécialités.
- **Désactiver plutôt que supprimer** : un élément utilisé (élève dans la classe, matière suivie) ne peut pas être supprimé (409), seulement désactivé. On ne casse jamais le profil d'un élève.
- **Codes stables** (`6e`, `terminale`, `mathematiques`) comme clés : lisibles dans les logs, les URLs (`/cours/mathematiques`) et les données Supabase (`notebooks.subject_code`).
- **Icônes** : le backend stocke un nom Lucide (`book-open`), le frontend le résout (`src/lib/subject-icons.ts`). Le backend ne dépend d'aucune bibliothèque UI ; ajouter une icône = une ligne côté frontend.
- Le catalogue est **public** (pas de JWT) : le formulaire d'inscription en a besoin avant toute connexion. Il ne contient aucune donnée personnelle et est mis en cache 5 min.

## 2. Profil élève

**Décision** : `akili.student_profiles` + `akili.student_subjects`, clé = `auth.users.id`. `GET /api/profiles/me` **crée** le profil au premier appel à partir du `user_metadata` saisi à l'inscription (prénom, classe, accords).

- **Élève** : aucune étape en plus après l'inscription, et les comptes existants n'ont rien à refaire. Si la classe manque (ancien compte), une fenêtre la demande une fois.
- `user_metadata` est modifiable par l'utilisateur : il sert **uniquement à pré-remplir**, jamais à autoriser. Les droits admin viennent de `app_metadata.roles` (modifiable seulement côté serveur Supabase).
- Changer de classe réinitialise les matières au programme par défaut de la nouvelle classe : l'élève qui passe en 1re récupère le bon tronc commun, puis choisit ses spécialités.
- Pas de clé étrangère vers `auth.users` : ce schéma appartient à Supabase et le backend n'a pas à en dépendre.

## 3. Cours ↔ matière

**Décision** : colonne `public.notebooks.subject_code` (migration `supabase/migrations/20261120090000_notebook_subject.sql`), écrite par le frontend avec supabase-js.

- Le cours (notebook) reste entièrement dans le domaine Supabase : la RLS existante couvre aussi cette colonne, la suppression d'un cours n'a rien à synchroniser.
- Alternative écartée : une table `akili.course_subjects` côté backend, qui aurait dupliqué la propriété des notebooks et laissé des lignes orphelines à chaque suppression.
- L'écran **Cours** affiche les cours « à ranger » (sans matière) pour classer l'existant en un clic.

## 4. Lecture des cours par le backend

**Décision** : le backend lit `notebooks` et `sources` **via l'API REST Supabase, avec le JWT de l'élève** (`apikey` = clé publique, `Authorization` = token de l'élève).

- **Sécurité** : la RLS de l'équipe s'applique telle quelle. Un élève ne peut générer un quiz que sur *ses* cours, sans que le backend reçoive le moindre droit sur `public.*` ni la clé secrète.
- Alternative écartée : `GRANT SELECT` + policy spéciale pour `akili_backend`, qui aurait donné au backend un accès en lecture à tous les cours de tous les élèves.
- La clé utilisée est la clé **publique** (`sb_publishable_…`), qui est déjà dans le frontend.

## 5. Génération des séances de révision

> Mise à jour 22/11 : les **quiz** sont générés par le workflow de l'équipe (Edge Function `generate-quiz`), voir §6. Le backend ne génère plus que les séances.

**Décision** : un port `SessionGenerator` avec trois implémentations, choisies par `SESSION_GENERATOR` :

| Valeur | Quand | Licence |
|---|---|---|
| `openai-compatible` | API `/chat/completions` : **Ollama / vLLM** (modèle open source auto-hébergé), Mistral, OpenAI… | dépend du modèle |
| `n8n` | si l'équipe veut orchestrer la génération dans n8n (webhook, même principe que les Edge Functions) | n8n : Sustainable Use License |
| `none` | défaut : la génération répond « pas encore configurée » (503) | — |

- **Pourquoi pas seulement n8n** : l'accès à l'instance n8n n'est toujours pas confirmé (question ouverte). Sans alternative, les séances (cœur du produit) seraient bloquées.
- **Recommandation** :
  - en dev : **Ollama** (MIT) avec un modèle open source (Qwen 2.5 7B ou Mistral 7B, Apache 2.0), gratuit, local, aucune donnée ne sort du poste ;
  - en prod : **Mistral** (API hébergée dans l'UE), ou un modèle open source auto-hébergé sur un serveur européen. Les cours d'élèves mineurs ne doivent pas partir chez un fournisseur hors UE sans analyse RGPD.
- **Un seul format** de prompt et de réponse (`SessionPrompt`, `docs/generation-seances.md`) : on change de fournisseur sans toucher au reste.
- **Validation stricte** (`GeneratedSessionSanitizer`) : une question sans bonne réponse cohérente, avec des options en double ou d'un type inconnu est écartée. Si moins de la moitié est valide, l'élève reçoit « réessaie » plutôt qu'un quiz faux. Le HTML est retiré (le modèle lit des documents arbitraires) et le frontend n'utilise plus `dangerouslySetInnerHTML`.
- **Garde-fou anti-injection** : le prompt indique que le cours est une donnée et qu'il faut ignorer les instructions qu'il contient.
- **Coût maîtrisé** : contenu tronqué à `SESSION_MAX_CONTENT_CHARS`, limite de générations par élève et par jour (règle `DAILY_GENERATION_LIMIT`, modifiable).
- **Synchrone** (le modèle répond en 5 s à 3 min selon la machine, délai `SESSION_TIMEOUT` = 180 s par défaut, avec un écran d'attente côté frontend) : c'est le plus simple et ça suffit à ce volume. Si les temps s'allongent, passer à un job asynchrone avec polling, sans changer le contrat du frontend.

## 6. Séance ≠ quiz (révisé le 22/11)

**Décision** : deux parcours, deux moteurs, un seul système d'XP.

- **Séance de révision** (la DA des maquettes) : générée et corrigée par le backend, stockée dans `akili.revision_sessions` / `session_*`. Questions surtout ouvertes, correction **immédiate**, 3 essais, indice, « Passer ». C'est un apprentissage.
- **Quiz du Studio** : le workflow existait déjà côté équipe (Edge Function `generate-quiz` + n8n, tables `public.quizzes` / `quiz_questions` / `quiz_attempts`). On le réutilise au lieu de doublonner : les tables quiz ajoutées dans `akili` ont été supprimées (migration V6, qui renomme le reste en `session_*`). Le frontend lit le quiz avec supabase-js et envoie les réponses à `POST /api/quiz-results`.
- **XP aussi pour les quiz** : le backend relit les bonnes réponses dans `public.quiz_questions` avec le token de l'élève et calcule les XP lui-même (`xp_events.quiz_id`). Limite connue : `correct_answer` est lisible par l'élève via la RLS de l'équipe ; triche possible, acceptée pour la bêta et bornée par `MAX_REWARDED_COMPLETIONS_PER_DAY` (3 fois par séance ou quiz et par jour, puis 0 XP avec un message). Correction durable : une vue `public.quiz_questions_public` sans `correct_answer`, à proposer à l'équipe.
- **Alternative écartée** : générer aussi les quiz par le backend (plus étanche, mais doublon du workflow équipe et deux formats de quiz en base).

## 6 bis. Admin = gestionnaire

**Décision** : un compte `app_metadata.roles = ["admin"]` n'a **pas** d'espace élève. Il arrive sur `/admin` (tableau de bord, élèves inscrits, catalogue, réglages, compte) ; les routes élève lui répondent 403 et aucun profil, XP ou accord n'est créé pour lui. Raison : l'admin gère la plateforme (catalogue, barème, documents, suivi des inscrits), ce n'est ni un élève ni un parent.

- Liste des élèves : prénom, email du parent (copié depuis le token à chaque connexion, `student_profiles.email`), classe, niveau, XP, séances, dernière activité ; fiche détaillée en lecture seule, sauf la correction d'XP tracée.
- Le rôle est lu côté frontend dans `user.app_metadata.roles` uniquement pour l'aiguillage ; c'est le backend qui fait foi.

## 7. Correction et XP côté serveur (anti-triche)

**Décision** : le navigateur ne reçoit **jamais** les bonnes réponses avant d'avoir répondu. Toute correction est faite par le backend (`AnswerChecker`), et l'indice n'est envoyé que sur demande (`POST …/hint`), ce qui permet d'en tenir compte.

- L'esquisse prévoyait `POST /api/xp/award`. Cette route **n'existe pas** : un endpoint où le client déclare ses propres XP est trichable en une ligne de console. Les XP sont calculés par le serveur à la clôture d'une tentative. Seul un admin peut corriger un total (`POST /api/admin/gamification/xp-adjustments`, avec une note obligatoire).
- **Journal** (`akili.xp_events`) plutôt qu'un compteur : chaque point a une origine (bonne réponse, bonus, ajustement). On peut toujours expliquer un score, recalculer, auditer.
- **Barème modifiable** (`akili.game_rules`) : bonne réponse 10, après un essai 5, indice −3, séance terminée 20, sans faute 30, première séance du jour 15, quiz refait 50 %. Les bornes de chaque règle sont contrôlées.
- **Rejouer sans farmer** : refaire une séance ou un quiz déjà terminé rapporte 50 %, puis plus rien au-delà de 3 fois dans la journée (on encourage la révision, on décourage la boucle).
- **Double clôture impossible** : la tentative est verrouillée en base (`SELECT … FOR UPDATE`) pendant le calcul.
- **Niveaux** en base (`akili.levels`), éditables, avec validation (contigus, niveau 1 à 0 XP, seuils croissants).
- **Série de jours** calculée dans le fuseau `Europe/Paris` (`AKILI_TIMEZONE`) : réviser à 23 h 30 compte pour aujourd'hui.

## 8. Format d'API

- Erreurs : ProblemDetail (RFC 9457) avec un `code` stable (`course_empty`, `generation_limit_reached`, `invalid_subject`…) que le frontend peut tester, et un `detail` en français affichable tel quel.
- Ressources de l'élève sous `/me` ou filtrées par son id : la ressource d'un autre élève répond **404**, pas 403, pour ne pas révéler son existence.
- Admin sous `/api/admin/**`, protégé deux fois (filtre de sécurité + `@PreAuthorize`).

## 9. Tests

- **Unitaires** (barème, séries, niveaux, correction, validation des questions, clients HTTP avec `MockRestServiceServer`).
- **Intégration** sur un **vrai PostgreSQL** (Testcontainers, comme en CI) : migrations Flyway, mapping Hibernate validé, parcours complet d'une séance, quiz du Studio recorrigé, XP, rejeu et plafond, indice, limite quotidienne, accords, export/effacement, admin gestionnaire (liste des élèves, pas de profil élève). Supabase et le modèle sont simulés.
- Sans Docker, on peut pointer une base vide avec `AKILI_TEST_DB_URL`.
