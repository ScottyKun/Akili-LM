package com.akili.api.data.jpa;

/** Parcours par lequel l'accord a été donné. */
public enum ConsentMethod {
    /** Cases cochées dans le formulaire d'inscription. */
    SIGNUP,
    /** Écran d'accord affiché dans l'application (nouvelle version d'un document, compte ancien). */
    IN_APP
}
