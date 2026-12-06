-- V8 — Établissements et personnels.
-- Les rôles d'établissement ne passent pas par app_metadata (modifiable seulement avec la clé service_role,
-- que le backend n'a pas) : ils vivent ici. Une personne est invitée par son email ; son compte Supabase est
-- relié à l'invitation (user_id) à sa première connexion.

CREATE TABLE establishments (
    id         uuid         PRIMARY KEY,
    name       varchar(120) NOT NULL,
    city       varchar(80),
    active     boolean      NOT NULL DEFAULT true,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_establishments_name_city ON establishments (lower(name), lower(coalesce(city, '')));

-- ESTABLISHMENT_MANAGER : gère l'établissement (personnels, élèves rattachés).
-- SPECIALIST_TEACHER    : saisit le profil d'adaptation des élèves qu'il suit.
CREATE TABLE staff_members (
    id               uuid         PRIMARY KEY,
    establishment_id uuid         NOT NULL REFERENCES establishments (id) ON DELETE CASCADE,
    role             varchar(30)  NOT NULL CHECK (role IN ('ESTABLISHMENT_MANAGER', 'SPECIALIST_TEACHER')),
    email            varchar(320) NOT NULL,
    user_id          uuid,
    display_name     varchar(80),
    created_at       timestamptz  NOT NULL DEFAULT now(),
    updated_at       timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_staff_members_role_email ON staff_members (establishment_id, role, lower(email));
CREATE INDEX idx_staff_members_user ON staff_members (user_id) WHERE user_id IS NOT NULL;
CREATE INDEX idx_staff_members_email ON staff_members (lower(email));

-- Un élève appartient à un établissement au plus.
ALTER TABLE student_profiles
    ADD COLUMN establishment_id uuid REFERENCES establishments (id) ON DELETE SET NULL;
CREATE INDEX idx_student_profiles_establishment ON student_profiles (establishment_id);

-- Élèves suivis par un enseignant spécialisé.
CREATE TABLE teacher_students (
    staff_member_id uuid        NOT NULL REFERENCES staff_members (id) ON DELETE CASCADE,
    student_user_id uuid        NOT NULL REFERENCES student_profiles (user_id) ON DELETE CASCADE,
    created_at      timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (staff_member_id, student_user_id)
);

CREATE INDEX idx_teacher_students_student ON teacher_students (student_user_id);
