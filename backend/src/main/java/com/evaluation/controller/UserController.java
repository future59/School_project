package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ResetPasswordRequest;
import com.evaluation.dto.UserCreateRequest;
import com.evaluation.dto.UserResponse;
import com.evaluation.dto.UserUpdateRequest;
import com.evaluation.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * User management - ADMIN only.
 * GET /api/users?role=ADVISOR also feeds the class page's dropdowns.
 * There is no DELETE: users are disabled instead (history stays intact).
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<List<UserResponse>> list(@RequestParam(required = false) String role) {
        return ApiResponse.ok(userService.list(role));
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody UserCreateRequest request) {
        userService.create(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(org.springframework.security.core.Authentication authentication,
                                    @PathVariable Long id,
                                    @Valid @RequestBody UserUpdateRequest request) {
        userService.update(authentication.getName(), id, request);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request);
        return ApiResponse.ok(null);
    }
}
