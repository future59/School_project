package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.service.ScoreService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/scores/mine            - the logged-in student's own breakdown
 * GET /api/scores/class/{classId} - class ranking (rep/advisor of it, admin)
 * GET /api/scores/major/{majorId} - major ranking (advisor of it, admin)
 * (The service re-checks the scope on every ranking call.)
 */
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

    @GetMapping("/class/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR','CLASS_REP')")
    public ApiResponse<List<ScoreRow>> classRanking(Authentication authentication,
                                                    @PathVariable Long classId) {
        return ApiResponse.ok(scoreService.classRanking(authentication.getName(), classId));
    }

    @GetMapping("/major/{majorId}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVISOR')")
    public ApiResponse<List<ScoreRow>> majorRanking(Authentication authentication,
                                                    @PathVariable Long majorId) {
        return ApiResponse.ok(scoreService.majorRanking(authentication.getName(), majorId));
    }
}
