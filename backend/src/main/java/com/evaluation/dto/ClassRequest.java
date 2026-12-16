package com.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Create/update body for a class. Advisor and class rep can be null (unassigned). */
public class ClassRequest {

    @NotBlank(message = "Class name is required")
    private String name;

    @NotNull(message = "Major is required")
    private Long majorId;

    private Long advisorId;

    private Long classRepId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getMajorId() {
        return majorId;
    }

    public void setMajorId(Long majorId) {
        this.majorId = majorId;
    }

    public Long getAdvisorId() {
        return advisorId;
    }

    public void setAdvisorId(Long advisorId) {
        this.advisorId = advisorId;
    }

    public Long getClassRepId() {
        return classRepId;
    }

    public void setClassRepId(Long classRepId) {
        this.classRepId = classRepId;
    }
}
