package com.evaluation.dto;

import java.time.LocalDateTime;

/** One review history row for the UI, with the reviewer's name joined in. */
public class ReviewRecordResponse {

    private Long id;
    private String reviewerName;
    private String fromStatus;
    private String toStatus;
    private String action;
    private String comment;
    private LocalDateTime createdAt;

    public ReviewRecordResponse(Long id, String reviewerName, String fromStatus,
                                String toStatus, String action, String comment,
                                LocalDateTime createdAt) {
        this.id = id;
        this.reviewerName = reviewerName;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.action = action;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public String getAction() {
        return action;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
