package com.evaluation.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Everything the dashboard shows in one response:
 * headline numbers, applications by status and by category,
 * and average total scores per class (advisor: own classes, admin: all).
 */
public class DashboardResponse {

    private long studentCount;
    private long applicationCount;
    private long pendingFirst;
    private long pendingSecond;
    private long approvedCount;
    private List<StatusCount> byStatus;
    private List<CategoryCount> byCategory;
    private List<ClassAverage> classAverages;

    public DashboardResponse(long studentCount, long applicationCount,
                             long pendingFirst, long pendingSecond, long approvedCount,
                             List<StatusCount> byStatus, List<CategoryCount> byCategory,
                             List<ClassAverage> classAverages) {
        this.studentCount = studentCount;
        this.applicationCount = applicationCount;
        this.pendingFirst = pendingFirst;
        this.pendingSecond = pendingSecond;
        this.approvedCount = approvedCount;
        this.byStatus = byStatus;
        this.byCategory = byCategory;
        this.classAverages = classAverages;
    }

    public long getStudentCount() {
        return studentCount;
    }

    public long getApplicationCount() {
        return applicationCount;
    }

    public long getPendingFirst() {
        return pendingFirst;
    }

    public long getPendingSecond() {
        return pendingSecond;
    }

    public long getApprovedCount() {
        return approvedCount;
    }

    public List<StatusCount> getByStatus() {
        return byStatus;
    }

    public List<CategoryCount> getByCategory() {
        return byCategory;
    }

    public List<ClassAverage> getClassAverages() {
        return classAverages;
    }

    public static class StatusCount {
        private String status;
        private long count;

        public StatusCount(String status, long count) {
            this.status = status;
            this.count = count;
        }

        public String getStatus() {
            return status;
        }

        public long getCount() {
            return count;
        }
    }

    public static class CategoryCount {
        private String categoryName;
        private long count;

        public CategoryCount(String categoryName, long count) {
            this.categoryName = categoryName;
            this.count = count;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public long getCount() {
            return count;
        }
    }

    public static class ClassAverage {
        private Long classId;
        private String className;
        private BigDecimal average;

        public ClassAverage(Long classId, String className, BigDecimal average) {
            this.classId = classId;
            this.className = className;
            this.average = average;
        }

        public Long getClassId() {
            return classId;
        }

        public String getClassName() {
            return className;
        }

        public BigDecimal getAverage() {
            return average;
        }
    }
}
