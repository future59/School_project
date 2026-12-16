package com.evaluation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Create/update body for a bonus-point category. */
public class CategoryRequest {

    @NotNull(message = "Term is required")
    private Long termId;

    @NotBlank(message = "Category name is required")
    private String name;

    private String description;

    @NotNull(message = "Points cap is required")
    @DecimalMin(value = "0", message = "Points cap cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Points cap: at most 8 digits, 2 decimals")
    private BigDecimal pointsCap;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0", message = "Weight cannot be negative")
    @Digits(integer = 2, fraction = 4, message = "Weight: at most 2 digits, 4 decimals")
    private BigDecimal weight;

    private Integer sortOrder;

    public Long getTermId() {
        return termId;
    }

    public void setTermId(Long termId) {
        this.termId = termId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPointsCap() {
        return pointsCap;
    }

    public void setPointsCap(BigDecimal pointsCap) {
        this.pointsCap = pointsCap;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
