package com.evaluation.dto;

import java.math.BigDecimal;

/**
 * One row of a ranking table. Rank ties are broken by design decision D3:
 * total DESC, base DESC, deductions ASC, student number ASC, then
 * sequential ranks 1, 2, 3, ...
 */
public class ScoreRow {

    private int rank;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private BigDecimal baseScore;
    private BigDecimal bonusPoints;
    private BigDecimal deductions;
    private BigDecimal total;

    public ScoreRow(int rank, Long studentId, String studentNo, String studentName,
                    BigDecimal baseScore, BigDecimal bonusPoints,
                    BigDecimal deductions, BigDecimal total) {
        this.rank = rank;
        this.studentId = studentId;
        this.studentNo = studentNo;
        this.studentName = studentName;
        this.baseScore = baseScore;
        this.bonusPoints = bonusPoints;
        this.deductions = deductions;
        this.total = total;
    }

    public int getRank() {
        return rank;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public BigDecimal getBaseScore() {
        return baseScore;
    }

    public BigDecimal getBonusPoints() {
        return bonusPoints;
    }

    public BigDecimal getDeductions() {
        return deductions;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
