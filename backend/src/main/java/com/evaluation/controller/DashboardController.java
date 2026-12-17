package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.DashboardResponse;
import com.evaluation.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/dashboard - ADMIN/ADVISOR only; scope applied in the service. */
@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<DashboardResponse> dashboard(Authentication authentication) {
        return ApiResponse.ok(dashboardService.dashboard(authentication.getName()));
    }
}
