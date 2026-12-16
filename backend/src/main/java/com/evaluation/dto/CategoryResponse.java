package com.evaluation.dto;

import java.math.BigDecimal;

/** Category row for the UI, with the term label joined in. */
public class CategoryResponse {

    private Long id;
    private Long termId;
    private String termLabel;
    private String name;
    private String description;
    private BigDecimal pointsCap;
    private BigDecimal weight;
    private Integer sortOrder;

    public CategoryResponse(Long id, Long termId, String termLabel, String name,
                            String description, BigDecimal pointsCap,
                            BigDecimal weight, Integer sortOrder) {
        this.id = id;
        this.termId = termId;
        this.termLabel = termLabel;
        this.name = name;
        this.description = description;
        this.pointsCap = pointsCap;
        this.weight = weight;
        this.sortOrder = sortOrder;
    }

    public Long getId() {
        return id;
    }

    public Long getTermId() {
        return termId;
    }

    public String getTermLabel() {
        return termLabel;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPointsCap() {
        return pointsCap;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }
}
