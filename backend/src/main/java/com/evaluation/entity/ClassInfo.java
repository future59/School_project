package com.evaluation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * One row of the class table. Named ClassInfo (not Class) so the name never
 * collides with java.lang.Class.
 * advisor_id / class_rep_id point at users (design decisions D4 / D5).
 */
@TableName("class")
public class ClassInfo {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long majorId;
    private Long advisorId;
    private Long classRepId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getMajorId() {
        return majorId;
    }

    public void setMajorId(Long majorId) {
        this.majorId = majorId;
    }

    public Long getAdvisorId() {
        return advisorId;
    }

    public void setAdvisorId(Long advisorId) {
        this.advisorId = advisorId;
    }

    public Long getClassRepId() {
        return classRepId;
    }

    public void setClassRepId(Long classRepId) {
        this.classRepId = classRepId;
    }
}
