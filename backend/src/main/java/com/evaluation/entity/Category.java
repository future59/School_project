package com.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;

/**
 * One bonus-point category of one evaluation term.
 * points_cap and weight live in the DATABASE and are edited by the admin
 * (never hard-coded) - design decision D2 uses them in the score formula.
 */
@TableName("category")
public class Category {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long termId;
    private String name;
    private String description;
    private BigDecimal pointsCap;
    private BigDecimal weight;
    private Integer sortOrder;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
