-- V3 — Profils élève et consentements (RGPD).
-- user_id = auth.users.id (Supabase) ; pas de clé étrangère vers le schéma auth, qui appartient à Supabase.

CREATE TABLE student_profiles (
    user_id    uuid        PRIMARY KEY,
    first_name varchar(60),
    grade_code varchar(20) REFERENCES grades (code) ON UPDATE CASCADE ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE student_subjects (
    user_id      uuid        NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    subject_code varchar(40) NOT NULL REFERENCES subjects (code) ON UPDATE CASCADE ON DELETE CASCADE,
    PRIMARY KEY (user_id, subject_code)
);

-- Documents juridiques versionnés. La version « en vigueur » d'un type est la plus récente publiée.
-- Publier une nouvelle version redemande l'accord de tous les utilisateurs.
CREATE TABLE legal_documents (
    id           uuid         PRIMARY KEY,
    type         varchar(30)  NOT NULL CHECK (type IN ('TERMS', 'PRIVACY', 'PARENTAL_CONSENT')),
    version      varchar(30)  NOT NULL,
    title        varchar(120) NOT NULL,
    content      text         NOT NULL,
    published_at timestamptz  NOT NULL DEFAULT now(),
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (type, version)
);

-- Preuve d'accord : qui, quel document (donc quelle version), quand, par quel parcours.
-- Pas d'adresse IP ni d'user-agent : minimisation des données (mineurs).
CREATE TABLE consents (
    id          uuid        PRIMARY KEY,
    user_id     uuid        NOT NULL,
    document_id uuid        NOT NULL REFERENCES legal_documents (id),
    method      varchar(20) NOT NULL CHECK (method IN ('SIGNUP', 'IN_APP')),
    accepted_at timestamptz NOT NULL,
    UNIQUE (user_id, document_id)
);

CREATE INDEX idx_consents_user ON consents (user_id);

INSERT INTO legal_documents (id, type, version, title, content) VALUES
(gen_random_uuid(), 'TERMS', '0.1', 'Conditions d''utilisation',
'> **Brouillon à faire valider juridiquement avant toute mise en production.**

## Objet
AKILI est un service de révision qui aide les collégiens et lycéens à apprendre à partir de leurs propres cours.

## Compte
Le compte est créé et géré par un parent ou tuteur légal, qui reste responsable de son utilisation.

## Contenus
Les cours importés restent la propriété de leur auteur. Ils servent uniquement à générer des exercices pour l''élève.

## Intelligence artificielle
Les questions et corrections sont générées automatiquement et peuvent contenir des erreurs.'),
(gen_random_uuid(), 'PRIVACY', '0.1', 'Politique de confidentialité',
'> **Brouillon à faire valider juridiquement avant toute mise en production.**

## Données collectées
Prénom, classe, matières suivies, email du parent, cours importés, résultats aux exercices et points d''expérience.

## Finalités
Fournir les séances de révision, adapter les exercices au niveau de l''élève et suivre sa progression.

## Durée de conservation
Tant que le compte est actif. Les données sont supprimées à la demande du parent.

## Vos droits
Accès, rectification, export et suppression depuis l''écran Profil, ou par email au responsable du traitement.'),
(gen_random_uuid(), 'PARENTAL_CONSENT', '0.1', 'Autorisation parentale',
'> **Brouillon à faire valider juridiquement avant toute mise en production.**

Je certifie être titulaire de l''autorité parentale sur l''élève qui utilisera ce compte, et j''autorise
l''utilisation d''AKILI par mon enfant dans les conditions décrites par les conditions d''utilisation et la
politique de confidentialité.');
