package com.evaluation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Body of PUT /api/base-scores/{studentId}: the 0-100 base score (D1). */
public class BaseScoreUpsertRequest {

    @NotNull(message = "Score is required")
    @DecimalMin(value = "0", message = "Score cannot be negative")
    @DecimalMax(value = "100", message = "Score cannot exceed 100")
    @Digits(integer = 3, fraction = 2, message = "Score: at most 3 digits, 2 decimals")
    private BigDecimal score;

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }
}
