package com.evaluation.excel;

import com.alibaba.excel.annotation.ExcelProperty;

import java.math.BigDecimal;

/**
 * One row of the base-score Excel import/template:
 * column A = student number, column B = score (0-100).
 */
public class BaseScoreRow {

    @ExcelProperty("studentNo")
    private String studentNo;

    @ExcelProperty("score")
    private BigDecimal score;

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }
}
