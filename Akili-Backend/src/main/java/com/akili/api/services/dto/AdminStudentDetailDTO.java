package com.akili.api.services.dto;

import java.util.List;

public record AdminStudentDetailDTO(AdminStudentDTO student, List<SubjectDTO> subjects, ProgressDTO progress, List<ConsentDTO> consents) {
}
