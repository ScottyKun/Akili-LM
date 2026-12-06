package com.akili.api.services.dto;

import java.util.List;

/** Établissement avec ses personnels et ses élèves (écran d'administration). */
public record EstablishmentDetailDTO(EstablishmentDTO establishment, List<StaffMemberDTO> staff, List<EstablishmentStudentDTO> students) {
}
