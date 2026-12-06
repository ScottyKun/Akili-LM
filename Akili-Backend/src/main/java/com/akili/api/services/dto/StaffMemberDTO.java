package com.akili.api.services.dto;

import com.akili.api.data.jpa.StaffRole;

import java.util.List;
import java.util.UUID;

/**
 * Personnel d'un établissement.
 *
 * @param linked     la personne s'est déjà connectée avec cet email (compte relié)
 * @param studentIds élèves suivis (enseignant spécialisé)
 */
public record StaffMemberDTO(UUID id, StaffRole role, String email, String displayName, boolean linked, List<UUID> studentIds) {
}
