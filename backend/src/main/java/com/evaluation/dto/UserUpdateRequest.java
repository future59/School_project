package com.evaluation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Update body for a user. The username is immutable; real name, role,
 * student number, class and enabled can change. No password field - password
 * changes go through the dedicated reset-password endpoint.
 */
public class UserUpdateRequest {

    @NotBlank(message = "Real name is required")
    private String realName;

    @NotBlank(message = "Role is required")
    private String role;

    private String studentNo;

    private Long classId;

    @NotNull(message = "Enabled is required")
    private Boolean enabled;

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
