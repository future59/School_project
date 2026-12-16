package com.evaluation.dto;

/** User row for the UI. Contains no password and no hash. */
public class UserResponse {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String studentNo;
    private Long classId;
    private String className;
    private Boolean enabled;

    public UserResponse(Long id, String username, String realName, String role,
                        String studentNo, Long classId, String className, Boolean enabled) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.studentNo = studentNo;
        this.classId = classId;
        this.className = className;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public String getRole() {
        return role;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public Long getClassId() {
        return classId;
    }

    public String getClassName() {
        return className;
    }

    public Boolean getEnabled() {
        return enabled;
    }
}
