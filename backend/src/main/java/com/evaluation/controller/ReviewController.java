package com.evaluation.controller;

import com.evaluation.common.ApiResponse;
import com.evaluation.dto.ApplicationResponse;
import com.evaluation.dto.BatchReviewRequest;
import com.evaluation.dto.ReviewRecordResponse;
import com.evaluation.dto.ReviewRequest;
import com.evaluation.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Review endpoints.
 * GET  /api/reviews/first            - class rep's queue
 * POST /api/reviews/first/{id}       - approve / reject / return (class rep)
 * GET  /api/reviews/second           - advisor's queue
 * POST /api/reviews/second/{id}      - approve (+ points) / reject / return (advisor)
 * POST /api/reviews/second/batch     - batch approve (advisor)
 * GET  /api/reviews/{id}/history     - review history (owner / scoped reviewers / admin)
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/first")
    @PreAuthorize("hasRole('CLASS_REP')")
    public ApiResponse<List<ApplicationResponse>> firstQueue(Authentication authentication) {
        return ApiResponse.ok(reviewService.firstQueue(authentication.getName()));
    }

    @PostMapping("/first/{applicationId}")
    @PreAuthorize("hasRole('CLASS_REP')")
    public ApiResponse<Void> firstReview(Authentication authentication,
                                         @PathVariable Long applicationId,
                                         @Valid @RequestBody ReviewRequest request) {
        reviewService.firstReview(authentication.getName(), applicationId,
                request.getAction(), request.getComment());
        return ApiResponse.ok(null);
    }

    @GetMapping("/second")
    @PreAuthorize("hasRole('ADVISOR')")
    public ApiResponse<List<ApplicationResponse>> secondQueue(Authentication authentication) {
        return ApiResponse.ok(reviewService.secondQueue(authentication.getName()));
    }

    @PostMapping("/second/{applicationId}")
    @PreAuthorize("hasRole('ADVISOR')")
    public ApiResponse<Void> secondReview(Authentication authentication,
                                          @PathVariable Long applicationId,
                                          @Valid @RequestBody ReviewRequest request) {
        reviewService.secondReview(authentication.getName(), applicationId,
                request.getAction(), request.getComment(), request.getPointsApproved());
        return ApiResponse.ok(null);
    }

    @PostMapping("/second/batch")
    @PreAuthorize("hasRole('ADVISOR')")
    public ApiResponse<Integer> batch(Authentication authentication,
                                      @Valid @RequestBody BatchReviewRequest request) {
        int done = reviewService.batchApprove(authentication.getName(),
                request.getIds(), request.getComment());
        return ApiResponse.ok(done);
    }

    @GetMapping("/{applicationId}/history")
    public ApiResponse<List<ReviewRecordResponse>> history(Authentication authentication,
                                                           @PathVariable Long applicationId) {
        return ApiResponse.ok(reviewService.history(authentication.getName(), applicationId));
    }
}
