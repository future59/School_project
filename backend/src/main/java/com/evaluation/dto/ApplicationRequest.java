package com.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Create/update body for an application. The term is NOT in the body:
 * the backend always uses the ACTIVE evaluation term (D6) so a student
 * cannot file into a past term.
 */
public class ApplicationRequest {

    @NotNull(message = "Category is required")
    private Long categoryId;

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title: at most 200 characters")
    private String title;

    @Size(max = 2000, message = "Description: at most 2000 characters")
    private String description;

    @NotNull(message = "Points are required")
    @DecimalMin(value = "0.01", message = "Points must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Points: at most 8 digits, 2 decimals")
    private BigDecimal pointsRequested;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPointsRequested() {
        return pointsRequested;
    }

    public void setPointsRequested(BigDecimal pointsRequested) {
        this.pointsRequested = pointsRequested;
    }
}
