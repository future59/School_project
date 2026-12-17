package com.evaluation.dto;

/** Answer of GET /api/auth/me. Contains no password and no hash. */
public class UserInfoResponse {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String studentNo;
    private Long classId;

    public UserInfoResponse(Long id, String username, String realName, String role,
                            String studentNo, Long classId) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.studentNo = studentNo;
        this.classId = classId;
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
}
