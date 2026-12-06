package com.akili.api.services.mappers;

import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.GradeSubject;
import com.akili.api.data.jpa.Subject;
import com.akili.api.services.dto.GradeDTO;
import com.akili.api.services.dto.GradeRefDTO;
import com.akili.api.services.dto.GradeRequestDTO;
import com.akili.api.services.dto.GradeSubjectDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.dto.SubjectRequestDTO;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CatalogMapper {

    public SubjectDTO toResponse(Subject subject) {
        if (subject == null) {
            return null;
        }
        return new SubjectDTO(subject.getCode(), subject.getLabel(), subject.getIcon(), subject.getColor(),
                subject.getSortOrder(), subject.isActive());
    }

    public GradeDTO toResponse(Grade grade, List<GradeSubject> curriculum) {
        List<GradeSubjectDTO> subjects = curriculum.stream()
                .map(gs -> new GradeSubjectDTO(gs.getSubjectCode(), gs.getSortOrder(), gs.isDefaultSelected()))
                .toList();
        return new GradeDTO(grade.getCode(), grade.getSortOrder(), grade.isActive(), subjects);
    }

    public GradeRefDTO toRef(Grade grade) {
        return grade == null ? null : new GradeRefDTO(grade.getCode());
    }

    public void applyUpdates(Grade grade, GradeRequestDTO request) {
        if (request.sortOrder() != null) {
            grade.setSortOrder(request.sortOrder());
        }
        if (request.active() != null) {
            grade.setActive(request.active());
        }
    }

    public void applyUpdates(Subject subject, SubjectRequestDTO request) {
        subject.setLabel(request.label().trim());
        subject.setIcon(request.icon());
        subject.setColor(request.color().toUpperCase());
        if (request.sortOrder() != null) {
            subject.setSortOrder(request.sortOrder());
        }
        if (request.active() != null) {
            subject.setActive(request.active());
        }
    }
}
