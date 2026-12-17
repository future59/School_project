package com.evaluation.controller;

import com.evaluation.service.ExportService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Excel exports (Stage 9):
 * GET /api/exports/class-ranking?classId=  - the class's ranked sheet
 * GET /api/exports/student-report?studentId= - one student's full report
 * Scope is re-checked inside ExportService/ScoreService. Headers are set
 * ONLY after the service succeeded, so business errors still answer with
 * the normal {code, message} envelope.
 */
@RestController
@RequestMapping("/api/exports")
public class ExportController {

    private static final String XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/class-ranking")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','CLASS_REP')")
    public void classRanking(Authentication authentication,
                             @RequestParam Long classId,
                             HttpServletResponse response) throws IOException {
        byte[] content = exportService.classRanking(authentication.getName(), classId);
        response.setContentType(XLSX);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"class-ranking-" + classId + ".xlsx\"");
        response.getOutputStream().write(content);
    }

    @GetMapping("/student-report")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','STUDENT','CLASS_REP')")
    public void studentReport(Authentication authentication,
                              @RequestParam Long studentId,
                              HttpServletResponse response) throws IOException {
        byte[] content = exportService.studentReport(authentication.getName(), studentId);
        response.setContentType(XLSX);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"student-report-" + studentId + ".xlsx\"");
        response.getOutputStream().write(content);
    }
}
