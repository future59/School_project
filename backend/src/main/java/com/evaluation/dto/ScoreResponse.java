package com.evaluation.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * The MVP score: total = base score + sum of category contributions
 * - deductions. Base scores and deductions arrive in Stage 8; they are
 * reported as 0 here so the shape is already final.
 */
public class ScoreResponse {

    private BigDecimal baseScore;
    private BigDecimal deductions;
    private List<CategoryContribution> contributions;
    private BigDecimal total;

    public ScoreResponse(BigDecimal baseScore, BigDecimal deductions,
                         List<CategoryContribution> contributions, BigDecimal total) {
        this.baseScore = baseScore;
        this.deductions = deductions;
        this.contributions = contributions;
        this.total = total;
    }

    public BigDecimal getBaseScore() {
        return baseScore;
    }

    public BigDecimal getDeductions() {
        return deductions;
    }

    public List<CategoryContribution> getContributions() {
        return contributions;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
