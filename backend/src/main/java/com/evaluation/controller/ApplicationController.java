package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ApplicationRequest;
import com.evaluation.dto.ApplicationResponse;
import com.evaluation.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Student side of applications:
 * POST /api/applications        - submit (STUDENT / CLASS_REP)
 * GET  /api/applications/mine   - my own applications
 * GET  /api/applications/{id}   - one application (owner or admin; the
 *                                 service re-checks ownership)
 * PUT  /api/applications/{id}   - edit + resubmit (only when RETURNED)
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<Void> submit(Authentication authentication,
                                    @Valid @RequestBody ApplicationRequest request) {
        applicationService.submit(authentication.getName(), request);
        return ApiResponse.ok(null);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<List<ApplicationResponse>> mine(Authentication authentication) {
        return ApiResponse.ok(applicationService.listMine(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ApplicationResponse> get(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(applicationService.get(authentication.getName(), id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<Void> update(Authentication authentication, @PathVariable Long id,
                                    @Valid @RequestBody ApplicationRequest request) {
        applicationService.update(authentication.getName(), id, request);
        return ApiResponse.ok(null);
    }
}
