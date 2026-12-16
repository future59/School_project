package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.common.DownloadFile;
import com.evaluation.service.AttachmentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * POST   /api/applications/{id}/attachments - upload (owner, editable status)
 * GET    /api/attachments/{id}              - download (permission checked)
 * DELETE /api/attachments/{id}              - remove (owner, editable status)
 */
@RestController
@RequestMapping("/api")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping("/applications/{applicationId}/attachments")
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<Void> upload(Authentication authentication,
                                    @PathVariable Long applicationId,
                                    @RequestParam("file") MultipartFile file) {
        attachmentService.upload(authentication.getName(), applicationId, file);
        return ApiResponse.ok(null);
    }

    @GetMapping("/attachments/{id}")
    public ResponseEntity<byte[]> download(Authentication authentication, @PathVariable Long id) {
        DownloadFile file = attachmentService.download(authentication.getName(), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + file.originalName().replace("\"", "") + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }

    @DeleteMapping("/attachments/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        attachmentService.delete(authentication.getName(), id);
        return ApiResponse.ok(null);
    }
}
