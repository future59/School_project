package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.TermResponse;
import com.evaluation.service.TermService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/terms - any logged-in user (needed by the category page's selector). */
@RestController
@RequestMapping("/api/terms")
public class TermController {

    private final TermService termService;

    public TermController(TermService termService) {
        this.termService = termService;
    }

    @GetMapping
    public ApiResponse<List<TermResponse>> list() {
        return ApiResponse.ok(termService.list());
    }
}
