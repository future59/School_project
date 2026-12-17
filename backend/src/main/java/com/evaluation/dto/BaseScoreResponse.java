package com.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One base-score row for the UI, with student and entered-by names joined in. */
public class BaseScoreResponse {

    private Long studentId;
    private String studentNo;
    private String studentName;
    private String className;
    private BigDecimal score;
    private String enteredByName;
    private LocalDateTime updatedAt;

    public BaseScoreResponse(Long studentId, String studentNo, String studentName,
                             String className, BigDecimal score, String enteredByName,
                             LocalDateTime updatedAt) {
        this.studentId = studentId;
        this.studentNo = studentNo;
        this.studentName = studentName;
        this.className = className;
        this.score = score;
        this.enteredByName = enteredByName;
        this.updatedAt = updatedAt;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getClassName() {
        return className;
    }

    public BigDecimal getScore() {
        return score;
    }

    public String getEnteredByName() {
        return enteredByName;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
