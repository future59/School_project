package com.evaluation.dto;

/** Answer of POST /api/auth/login. Contains no password and no hash. */
public class LoginResponse {

    private String token;
    private Long id;
    private String username;
    private String realName;
    private String role;

    public LoginResponse(String token, Long id, String username, String realName, String role) {
        this.token = token;
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.role = role;
    }

    public String getToken() {
        return token;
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
}
