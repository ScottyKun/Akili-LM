# Séances de révision et quiz du Studio

Deux parcours, deux moteurs :

| | Séance de révision | Quiz du Studio |
|---|---|---|
| Génération | **backend** (IA locale Ollama, API compatible OpenAI, ou n8n) | Edge Function `generate-quiz` → workflow n8n de l'équipe |
| Stockage | schéma `akili` (`revision_sessions`, `session_*`) | `public.quizzes`, `public.quiz_questions`, `public.quiz_attempts` |
| Déroulé | une question à la fois, corrigée tout de suite, 3 essais, indice, « passer » | toutes les questions, validation à la fin |
| Correction | backend (les réponses ne quittent jamais le serveur avant d'avoir répondu) | backend : `POST /api/quiz-results` relit les bonnes réponses dans `public.quiz_questions` |
| XP | oui | oui (même barème, même plafond quotidien) |

## Quiz du Studio

1. Le frontend appelle `supabase.functions.invoke('generate-quiz', {body: {notebook_id, num_questions}})`.
   La fonction vérifie que le cours appartient à l'élève puis appelle `QUIZ_GENERATION_WEBHOOK_URL`
   (en-tête `NOTEBOOK_GENERATION_AUTH`), qui écrit le quiz dans les tables `public`.
2. Le frontend lit le quiz et ses questions avec supabase-js (RLS : uniquement les quiz de l'élève).
3. À la validation : `POST /api/quiz-results {quizId, answers: [{questionId, optionId}], hintsUsed, durationSeconds}`.
   Le backend relit les questions **avec le token de l'élève**, recorrige (id de l'option, texte de l'option en secours,
   vrai/faux), calcule les XP, puis écrit la tentative dans `public.quiz_attempts` (au mieux : un échec d'écriture
   n'empêche pas l'élève d'avoir sa correction).

Limite assumée pour la bêta : `correct_answer` est lisible par l'élève via l'API Supabase (RLS de l'équipe), donc un
élève motivé peut tricher sur un quiz. Le plafond `MAX_REWARDED_COMPLETIONS_PER_DAY` (3 par quiz et par jour, puis
0 XP) et la réduction des rejeux (`REPLAY_PERCENT`) limitent l'intérêt. Les séances, elles, restent étanches.

En local, `generate-quiz` ne fonctionne que si les secrets de la fonction sont définis
(`QUIZ_GENERATION_WEBHOOK_URL`, `NOTEBOOK_GENERATION_AUTH`) et le workflow n8n joignable ; sinon le Studio affiche
les quiz existants et la génération renvoie une erreur lisible.

## Séances de révision : fonctionnement

1. `POST /api/sessions {notebookId, questionCount?}`.
2. Le backend lit le cours via l'API REST Supabase **avec le token de l'élève** (RLS) :
   - `notebooks?id=eq.<id>` (titre, `subject_code`) ;
   - `sources?notebook_id=eq.<id>&processing_status=neq.failed` (texte des documents). Une source compte dès que son texte est en base : un texte collé tout de suite, un PDF ou une page web après extraction par n8n.
3. Il assemble le texte (tronqué à `SESSION_MAX_CONTENT_CHARS`, 12 000 caractères par défaut) et construit le prompt (`SessionPrompt`).
4. Il appelle le générateur configuré, valide la réponse (`GeneratedSessionSanitizer`) et l'enregistre.

## Configuration

```properties
# Ollama en local (open source, gratuit) : https://ollama.com
SESSION_GENERATOR=openai-compatible
SESSION_LLM_BASE_URL=http://localhost:11434/v1
SESSION_LLM_MODEL=qwen2.5:7b          # ou mistral, llama3.1…  (ollama pull qwen2.5:7b)
SESSION_LLM_RESPONSE_FORMAT=json_schema  # défaut : sortie forcée au format {title, questions} (Ollama ≥ 0.5)
SESSION_MAX_ATTEMPTS=2                 # 1 nouvel essai si la réponse est inexploitable
# Côté Ollama, agrandir la fenêtre de contexte (sinon le début du prompt, donc les consignes, est coupé) :
#   OLLAMA_CONTEXT_LENGTH=16384 ollama serve     (ou Environment=... dans le service systemd)

# Mistral (API hébergée dans l'UE)
SESSION_LLM_BASE_URL=https://api.mistral.ai/v1
SESSION_LLM_MODEL=mistral-small-latest
SESSION_LLM_API_KEY=...

# n8n
SESSION_GENERATOR=n8n
SESSION_N8N_WEBHOOK_URL=https://<instance>/webhook/akili-generate-session
SESSION_N8N_AUTH_HEADER=<valeur partagée, comme NOTEBOOK_GENERATION_AUTH>
```

Le backend a aussi besoin de `SUPABASE_PUBLISHABLE_KEY` pour lire les cours.

## Contrat du webhook n8n

Requête `POST` (en-tête `Authorization: <SESSION_N8N_AUTH_HEADER>`) :

```json
{
  "kind": "SESSION",
  "questionCount": 5,
  "language": "fr",
  "grade": "4e",
  "subject": "Mathématiques",
  "courseTitle": "Fonctions du second degré",
  "content": "## Chapitre 3\n…texte du cours…",
  "systemPrompt": "Tu es AKILI…",
  "userPrompt": "Classe : 4e …"
}
```

Le plus simple dans n8n : **Webhook** → **LLM** (`systemPrompt` en message système, `userPrompt` en message utilisateur, sortie JSON) → **Respond to Webhook** avec le JSON produit.

## Réponse attendue (n8n comme API directe)

```json
{
  "title": "Les fonctions du second degré",
  "questions": [
    {"type": "SHORT_ANSWER", "prompt": "Forme canonique de x^2-4x+3 ?", "acceptedAnswers": ["(x-2)^2-1"],
     "hint": "Complète le carré.", "explanation": "x^2-4x = (x-2)^2-4, donc f(x) = (x-2)^2-1."},
    {"type": "MULTIPLE_CHOICE", "prompt": "Sommet de f(x) = (x-2)^2-1 ?",
     "options": [{"key": "a", "text": "(2 ; -1)"}, {"key": "b", "text": "(-2 ; 1)"}], "correctOption": "a"},
    {"type": "TRUE_FALSE", "prompt": "Si Δ < 0, le trinôme a deux racines réelles.", "correctOption": "false"}
  ]
}
```

Règles appliquées à la réception :
- types acceptés : `MULTIPLE_CHOICE` / `TRUE_FALSE` / `SHORT_ANSWER`, plus les alias `qcm` et `vrai_faux` ;
- QCM : 2 à 6 options distinctes, `correctOption` = clé ou texte d'une option (les clés sont renumérotées a, b, c…) ;
- vrai/faux : `true`, `false`, `vrai` ou `faux` ;
- question ouverte : au moins une réponse dans `acceptedAnswers`. La comparaison ignore la casse, les accents, les espaces et `²` → `^2` ;
- HTML retiré et textes tronqués à la taille des colonnes ;
- si moins de la moitié des questions demandées sont valides : `502 generation_invalid`, et l'élève est invité à réessayer.

Le texte autour du JSON, comme un bloc ```json, est toléré, ainsi que les écarts de forme fréquents des petits
modèles : tableau de questions à la racine, séance enveloppée (`{"seance": {...}}`), clés en français ou en
snake_case (`titre`, `question`, `choix`, `reponse`, `correct_option`…), options en simples chaînes ou en objet.

## Diagnostic : « la génération ne marche pas » avec Ollama

1. Au démarrage, le backend écrit `Session generator: openai-compatible:qwen2.5:7b (timeout 180s)` : la config est lue.
2. Lors d'un échec, chercher dans la console du backend `LLM session generation failed` (cause exacte) ou
   `Generated session rejected` (réponse du modèle inexploitable). Le toast côté élève donne le `code` :
   - `generation_failed` / délai dépassé : un 7B sur CPU peut dépasser 2 minutes. `SESSION_TIMEOUT=300s`, ou un
     modèle plus léger (`ollama pull qwen2.5:3b`), ou `SESSION_MAX_CONTENT_CHARS=6000` ;
   - `generation_invalid` : le modèle a renvoyé trop peu de questions valides (le backend a déjà retenté
     `SESSION_MAX_ATTEMPTS` fois). Le log `Generated session rejected: … model output starts with: …` montre le début
     de la réponse. Causes habituelles :
     - contexte tronqué : Ollama coupe à 2048 ou 4096 jetons par défaut, or 12 000 caractères de cours + consignes
       dépassent 4 000 jetons. Lancer `OLLAMA_CONTEXT_LENGTH=16384 ollama serve` (un log
       `LLM output cut at the token limit` le signale aussi), ou baisser `SESSION_MAX_CONTENT_CHARS=6000` ;
     - Ollama trop ancien pour `json_schema` (`ollama -v` < 0.5) : mettre à jour, ou `SESSION_LLM_RESPONSE_FORMAT=json_object` ;
   - `course_empty` : aucune source avec du texte. Un PDF n'a de texte qu'après extraction par n8n : en local sans
     n8n, utiliser « Coller un texte ».
3. Vérifier Ollama seul : `curl http://localhost:11434/v1/models` doit lister le modèle.
