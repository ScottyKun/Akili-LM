package com.akili.api.services.dto;

import java.util.List;

/** Établissements où l'utilisateur connecté est enseignant spécialisé. */
public record TeacherAccountDTO(String email, String displayName, List<String> establishments) {
}
