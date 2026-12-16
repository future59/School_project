package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.LoginRequest;
import com.evaluation.dto.LoginResponse;
import com.evaluation.dto.UserInfoResponse;
import com.evaluation.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * POST /api/auth/login -> { token, username, realName, role }
 * GET  /api/auth/me    -> current user (the one the JWT belongs to)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserInfoResponse> me(Authentication authentication) {
        // The username was put into the SecurityContext by JwtAuthFilter.
        return ApiResponse.ok(authService.getMe(authentication.getName()));
    }
}
