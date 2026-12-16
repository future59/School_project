package com.evaluation.dto;

import java.math.BigDecimal;

/**
 * One row of the score breakdown: how many approved points a category has,
 * how they were capped and weighted, and the final contribution.
 * (Design decisions D2 sum-then-cap and D11 scale-2 HALF_UP.)
 */
public class CategoryContribution {

    private Long categoryId;
    private String categoryName;
    private BigDecimal approvedPoints;
    private BigDecimal cap;
    private BigDecimal weight;
    private BigDecimal contribution;

    public CategoryContribution(Long categoryId, String categoryName,
                                BigDecimal approvedPoints, BigDecimal cap,
                                BigDecimal weight, BigDecimal contribution) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.approvedPoints = approvedPoints;
        this.cap = cap;
        this.weight = weight;
        this.contribution = contribution;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public BigDecimal getApprovedPoints() {
        return approvedPoints;
    }

    public BigDecimal getCap() {
        return cap;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public BigDecimal getContribution() {
        return contribution;
    }
}
