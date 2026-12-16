package com.evaluation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Application row for the UI with category name, student info and its
 * attachments joined in. Never contains server-side file paths.
 */
public class ApplicationResponse {

    private Long id;
    private Long studentId;
    private String studentName;
    private String studentNo;
    private String className;
    private Long termId;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String description;
    private BigDecimal pointsRequested;
    private BigDecimal pointsApproved;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<AttachmentResponse> attachments;

    public ApplicationResponse(Long id, Long studentId, String studentName, String studentNo,
                               String className, Long termId, Long categoryId, String categoryName,
                               String title, String description, BigDecimal pointsRequested,
                               BigDecimal pointsApproved, String status,
                               LocalDateTime createdAt, LocalDateTime updatedAt,
                               List<AttachmentResponse> attachments) {
        this.id = id;
        this.studentId = studentId;
        this.studentName = studentName;
        this.studentNo = studentNo;
        this.className = className;
        this.termId = termId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.title = title;
        this.description = description;
        this.pointsRequested = pointsRequested;
        this.pointsApproved = pointsApproved;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.attachments = attachments;
    }

    public Long getId() {
        return id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getClassName() {
        return className;
    }

    public Long getTermId() {
        return termId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPointsRequested() {
        return pointsRequested;
    }

    public BigDecimal getPointsApproved() {
        return pointsApproved;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<AttachmentResponse> getAttachments() {
        return attachments;
    }
}
