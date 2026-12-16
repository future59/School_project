package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.service.ScoreService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/scores/mine - the logged-in student's own score breakdown. */
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreService scoreService;

    public ScoreController(ScoreService scoreService) {
        this.scoreService = scoreService;
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT','CLASS_REP')")
    public ApiResponse<ScoreResponse> mine(Authentication authentication) {
        return ApiResponse.ok(scoreService.myScore(authentication.getName()));
    }
}
