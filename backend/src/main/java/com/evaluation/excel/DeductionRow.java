package com.evaluation.excel;

import com.alibaba.excel.annotation.ExcelProperty;

import java.math.BigDecimal;

/**
 * One row of the deduction Excel import/template:
 * studentNo, amount, reason.
 */
public class DeductionRow {

    @ExcelProperty("studentNo")
    private String studentNo;

    @ExcelProperty("amount")
    private BigDecimal amount;

    @ExcelProperty("reason")
    private String reason;

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
