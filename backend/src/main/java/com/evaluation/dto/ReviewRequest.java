package com.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * One review action. action = APPROVE, REJECT or RETURN.
 * pointsApproved is used only by the advisor's approve (confirm points);
 * when omitted, the requested points are confirmed as-is.
 */
public class ReviewRequest {

    @NotBlank(message = "Action is required")
    private String action;

    @Size(max = 500, message = "Comment: at most 500 characters")
    private String comment;

    @DecimalMin(value = "0.01", message = "Approved points must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Approved points: at most 8 digits, 2 decimals")
    private BigDecimal pointsApproved;

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public BigDecimal getPointsApproved() {
        return pointsApproved;
    }

    public void setPointsApproved(BigDecimal pointsApproved) {
        this.pointsApproved = pointsApproved;
    }
}
