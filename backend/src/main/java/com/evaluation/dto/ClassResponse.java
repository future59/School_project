package com.evaluation.dto;

/**
 * Class row for the UI with the names joined in (major, advisor, rep),
 * so the frontend table never needs extra queries.
 */
public class ClassResponse {

    private Long id;
    private String name;
    private Long majorId;
    private String majorName;
    private Long advisorId;
    private String advisorName;
    private Long classRepId;
    private String classRepName;

    public ClassResponse(Long id, String name, Long majorId, String majorName,
                         Long advisorId, String advisorName,
                         Long classRepId, String classRepName) {
        this.id = id;
        this.name = name;
        this.majorId = majorId;
        this.majorName = majorName;
        this.advisorId = advisorId;
        this.advisorName = advisorName;
        this.classRepId = classRepId;
        this.classRepName = classRepName;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getMajorId() {
        return majorId;
    }

    public String getMajorName() {
        return majorName;
    }

    public Long getAdvisorId() {
        return advisorId;
    }

    public String getAdvisorName() {
        return advisorName;
    }

    public Long getClassRepId() {
        return classRepId;
    }

    public String getClassRepName() {
        return classRepName;
    }
}
