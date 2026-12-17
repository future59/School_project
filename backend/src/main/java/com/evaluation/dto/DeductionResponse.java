package com.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One deduction row for the UI, with student and entered-by names joined in. */
public class DeductionResponse {

    private Long id;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private String className;
    private BigDecimal amount;
    private String reason;
    private String enteredByName;
    private LocalDateTime createdAt;

    public DeductionResponse(Long id, Long studentId, String studentNo, String studentName,
                             String className, BigDecimal amount, String reason,
                             String enteredByName, LocalDateTime createdAt) {
        this.id = id;
        this.studentId = studentId;
        this.studentNo = studentNo;
        this.studentName = studentName;
        this.className = className;
        this.amount = amount;
        this.reason = reason;
        this.enteredByName = enteredByName;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public String getEnteredByName() {
        return enteredByName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
