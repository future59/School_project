package com.evaluation.dto;

import java.time.LocalDateTime;

/** Attachment row for the UI. The stored name on disk is never exposed. */
public class AttachmentResponse {

    private Long id;
    private String originalName;
    private String contentType;
    private Long size;
    private LocalDateTime uploadedAt;

    public AttachmentResponse(Long id, String originalName, String contentType,
                              Long size, LocalDateTime uploadedAt) {
        this.id = id;
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() {
        return id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public Long getSize() {
        return size;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
}
