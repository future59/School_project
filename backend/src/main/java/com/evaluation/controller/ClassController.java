package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ClassRequest;
import com.evaluation.dto.ClassResponse;
import com.evaluation.service.ClassService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/classes - any logged-in user.
 * POST/PUT/DELETE - ADMIN only.
 */
@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    @GetMapping
    public ApiResponse<List<ClassResponse>> list() {
        return ApiResponse.ok(classService.list());
    }

    @GetMapping("/{classId}/students")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','CLASS_REP')")
    public ApiResponse<List<com.evaluation.dto.UserResponse>> students(
            org.springframework.security.core.Authentication authentication,
            @PathVariable Long classId) {
        return ApiResponse.ok(classService.students(authentication.getName(), classId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> create(@Valid @RequestBody ClassRequest request) {
        classService.create(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody ClassRequest request) {
        classService.update(id, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        classService.delete(id);
        return ApiResponse.ok(null);
    }
}
