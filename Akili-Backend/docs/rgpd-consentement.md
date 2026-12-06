# RGPD et consentement — proposition pour AKILI

> Proposition technique d'un développeur, pas un avis juridique. Les textes (CGU, politique de confidentialité, autorisation parentale) livrés en base sont des **brouillons** à faire valider avant la mise en production.

## 1. Le cadre, en bref

- Les utilisateurs sont des **mineurs** (collège : 11–15 ans, lycée : 15–18 ans).
- En France, pour un service en ligne et un traitement fondé sur le **consentement**, un mineur de **moins de 15 ans** doit consentir **conjointement avec un titulaire de l'autorité parentale** (art. 45 de la loi Informatique et Libertés, recommandation n° 4 de la CNIL sur les droits numériques des mineurs).
- Le cœur du service (réviser ses cours) repose plutôt sur l'**exécution des CGU**, acceptées par le parent. Le consentement au sens strict vise les traitements **optionnels** (statistiques d'usage, cookies non essentiels…).

**Choix proposé** : le compte est **créé et détenu par le parent**. C'est déjà le cas aujourd'hui : l'email du compte est celui du parent, et c'est lui qui confirme l'inscription. Le parent accepte les CGU, la politique de confidentialité et une **autorisation parentale**, pour tous les élèves, y compris les 15 ans et plus (règle simple et protectrice ; à assouplir plus tard si besoin).

## 2. Ce qui est implémenté (Phase 3)

| Besoin | Implémentation |
|---|---|
| Documents versionnés | `akili.legal_documents` (type, version, titre, texte Markdown, date de publication). La version en vigueur est la plus récente. Page publique `/legal/:id`. |
| Preuve de l'accord | `akili.consents` : qui (`user_id`), quel document (donc quelle version), quand, par quel parcours (`SIGNUP` / `IN_APP`). |
| Accord à l'inscription | Le formulaire envoie les identifiants des versions acceptées dans `user_metadata.consent_document_ids`. Le backend les enregistre au premier appel. Nécessaire car l'inscription se fait avant toute session : l'email du parent est à confirmer. |
| Nouvelle version | Un admin publie une version (`POST /api/admin/legal/documents`). Chaque compte voit alors une fenêtre bloquante « Un parent doit valider » jusqu'à l'accord (`POST /api/consents`). |
| Anciens comptes | Même fenêtre : aucun accord tracé = documents « en attente ». |
| Droit d'accès / portabilité | `GET /api/me/export` : JSON de tout ce que le backend détient (profil, accords, quiz, tentatives, XP). Bouton « Télécharger mes données » dans Profil. |
| Droit à l'effacement (backend) | `DELETE /api/me/data` : supprime profil, quiz, tentatives, XP et accords. Bouton dans Profil, avec confirmation. |
| Minimisation | Pas de date de naissance (la classe suffit à adapter les questions), pas de nom de famille, pas d'adresse IP ni d'user-agent dans la preuve d'accord. |

## 3. Ce qui reste à faire (proposé)

1. **Faire valider les trois textes** par un juriste ou un DPO, puis les publier en version `1.0` depuis l'écran Administration.
2. **Suppression complète du compte**. Les cours (notebooks, fichiers dans Storage, vecteurs) et le compte de connexion sont dans Supabase, hors du backend. Je propose une Edge Function `delete-account` (clé `service_role`, côté serveur uniquement) qui :
   1. appelle `DELETE /api/me/data` avec le token de l'utilisateur ;
   2. supprime les fichiers Storage de ses cours ;
   3. supprime l'utilisateur (`auth.admin.deleteUser`), ce qui supprime en cascade `profiles` → `notebooks` → `sources` / `notes`.

   Le bouton « Supprimer mon compte » appellerait cette fonction.
3. **Sous-traitants et transferts** : lister dans la politique de confidentialité Supabase (région du projet), le fournisseur du modèle de génération et n8n. Privilégier un hébergement **UE** (voir `docs/decisions-phase3.md`, §5) et signer les DPA.
4. **Durées de conservation** : par exemple, suppression automatique des comptes inactifs depuis 2 ans, après un email d'avertissement au parent (tâche planifiée à ajouter).
5. **Registre des traitements** et, vu le public (mineurs) et l'usage d'IA, une **AIPD** (analyse d'impact) à envisager.
6. **Information adaptée à l'élève** (recommandation CNIL) : une version courte et lisible par un collégien des règles, en plus du texte juridique destiné au parent.
7. **Consentements optionnels** (statistiques d'usage, si on en ajoute) : même mécanisme, avec un type de document dédié et la possibilité de **retirer** l'accord.
8. **Accès des gestionnaires** (ajouté le 22/11) : l'écran Élèves montre aux admins le prénom, l'email du parent, la classe, la progression et les accords de chaque inscrit. À mentionner dans la politique de confidentialité (qui accède à quoi et pourquoi : support, suivi de la plateforme), et à réserver à un nombre réduit de comptes. L'email est recopié depuis le compte de connexion à chaque connexion et effacé avec `DELETE /api/me/data`.
9. **Tentatives de quiz du Studio** : `DELETE /api/me/data` efface les XP gagnés sur les quiz (schéma `akili`), mais pas les lignes de `public.quiz_attempts`, qui appartiennent aux tables de l'équipe et partent avec la suppression du compte (cascade sur `profiles`).
