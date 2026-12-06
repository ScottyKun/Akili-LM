package com.akili.api.data.jpa;

/** Rôle d'une personne dans un établissement (stocké en base, pas dans le JWT). */
public enum StaffRole {
    /** Gère l'établissement : personnels, élèves rattachés. */
    ESTABLISHMENT_MANAGER,
    /** Saisit le profil d'adaptation des élèves qu'il suit. */
    SPECIALIST_TEACHER
}
