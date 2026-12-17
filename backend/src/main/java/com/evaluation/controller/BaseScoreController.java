package com.evaluation.controller;

import com.alibaba.excel.EasyExcel;
import com.evaluation.common.ApiResponse;
import com.evaluation.dto.BaseScoreResponse;
import com.evaluation.dto.BaseScoreUpsertRequest;
import com.evaluation.dto.ImportResult;
import com.evaluation.service.BaseScoreService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * Base scores - ADVISOR (assigned classes) or ADMIN.
 * GET /api/base-scores?classId=      - one class's base scores
 * PUT /api/base-scores/{studentId}   - upsert one student's 0-100 score
 * POST /api/base-scores/import       - Excel import (classId + file)
 * GET  /api/base-scores/template     - download the empty Excel template
 */
@RestController
@RequestMapping("/api/base-scores")
@PreAuthorize("hasAnyRole('ADVISOR','ADMIN')")
public class BaseScoreController {

    private final BaseScoreService baseScoreService;

    public BaseScoreController(BaseScoreService baseScoreService) {
        this.baseScoreService = baseScoreService;
    }

    @GetMapping
    public ApiResponse<List<BaseScoreResponse>> list(Authentication authentication,
                                                     @RequestParam Long classId) {
        return ApiResponse.ok(baseScoreService.listForClass(authentication.getName(), classId));
    }

    @PutMapping("/{studentId}")
    public ApiResponse<Void> upsert(Authentication authentication,
                                    @PathVariable Long studentId,
                                    @Valid @RequestBody BaseScoreUpsertRequest request) {
        baseScoreService.upsert(authentication.getName(), studentId, request);
        return ApiResponse.ok(null);
    }

    @PostMapping("/import")
    public ApiResponse<ImportResult> importScores(Authentication authentication,
                                                  @RequestParam Long classId,
                                                  @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(baseScoreService.importScores(authentication.getName(), classId, file));
    }

    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"base-score-template.xlsx\"");
        EasyExcel.write(response.getOutputStream())
                .head(List.of(List.of("studentNo"), List.of("score")))
                .sheet("Base scores")
                .doWrite(List.of());
    }
}
