package com.evaluation.dto;

/** Evaluation term row for the UI. */
public class TermResponse {

    private Long id;
    private String academicYear;
    private Integer semester;
    private Boolean isActive;

    public TermResponse(Long id, String academicYear, Integer semester, Boolean isActive) {
        this.id = id;
        this.academicYear = academicYear;
        this.semester = semester;
        this.isActive = isActive;
    }

    public Long getId() {
        return id;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public Integer getSemester() {
        return semester;
    }

    public Boolean getIsActive() {
        return isActive;
    }
}
