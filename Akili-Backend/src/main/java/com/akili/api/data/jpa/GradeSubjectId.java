package com.akili.api.data.jpa;

import java.io.Serializable;
import java.util.Objects;

public class GradeSubjectId implements Serializable {

    private String gradeCode;
    private String subjectCode;

    public GradeSubjectId() {
    }

    public GradeSubjectId(String gradeCode, String subjectCode) {
        this.gradeCode = gradeCode;
        this.subjectCode = subjectCode;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GradeSubjectId other
                && Objects.equals(gradeCode, other.gradeCode)
                && Objects.equals(subjectCode, other.subjectCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(gradeCode, subjectCode);
    }
}
