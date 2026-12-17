package com.evaluation.controller;

import com.alibaba.excel.EasyExcel;
import com.evaluation.common.ApiResponse;
import com.evaluation.dto.DeductionRequest;
import com.evaluation.dto.DeductionResponse;
import com.evaluation.dto.ImportResult;
import com.evaluation.service.DeductionService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * Deductions - ADVISOR (assigned classes) or ADMIN.
 * GET    /api/deductions?classId=  - one class's deductions
 * POST   /api/deductions           - create (studentId, amount, reason)
 * DELETE /api/deductions/{id}      - remove one deduction
 * POST   /api/deductions/import    - Excel import (classId + file)
 * GET    /api/deductions/template  - download the empty Excel template
 */
@RestController
@RequestMapping("/api/deductions")
@PreAuthorize("hasAnyRole('ADVISOR','ADMIN')")
public class DeductionController {

    private final DeductionService deductionService;

    public DeductionController(DeductionService deductionService) {
        this.deductionService = deductionService;
    }

    @GetMapping
    public ApiResponse<List<DeductionResponse>> list(Authentication authentication,
                                                     @RequestParam Long classId) {
        return ApiResponse.ok(deductionService.listForClass(authentication.getName(), classId));
    }

    @PostMapping
    public ApiResponse<Void> create(Authentication authentication,
                                    @Valid @RequestBody DeductionRequest request) {
        deductionService.create(authentication.getName(), request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        deductionService.delete(authentication.getName(), id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/import")
    public ApiResponse<ImportResult> importDeductions(Authentication authentication,
                                                      @RequestParam Long classId,
                                                      @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(deductionService.importDeductions(authentication.getName(), classId, file));
    }

    @GetMapping("/template")
    public void template(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"deduction-template.xlsx\"");
        EasyExcel.write(response.getOutputStream())
                .head(List.of(List.of("studentNo"), List.of("amount"), List.of("reason")))
                .sheet("Deductions")
                .doWrite(List.of());
    }
}
