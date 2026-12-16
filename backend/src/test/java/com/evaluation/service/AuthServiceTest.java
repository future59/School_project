package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.dto.LoginRequest;
import com.evaluation.dto.LoginResponse;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.UserMapper;
import com.evaluation.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AuthService with a mocked UserMapper (no database needed).
 * The hash used below is the REAL hash of "123456" copied from sql/data.sql,
 * so this test also proves the seed data works with BCryptPasswordEncoder.
 */
class AuthServiceTest {

    private static final String SEED_HASH_123456 =
            "$2a$10$qzY9PIVEXv5yqN0PKfdfROWbpdFL3VdBk5yxmR8VvF5xLpbt.0OW.";

    private UserMapper userMapper;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtUtil jwtUtil = mock(JwtUtil.class);
        when(jwtUtil.createToken("admin", "ADMIN")).thenReturn("fake-token");
        authService = new AuthService(userMapper, passwordEncoder, jwtUtil);
    }

    private User user(String username, String role, boolean enabled) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(SEED_HASH_123456);
        u.setRealName("Test User");
        u.setRole(role);
        u.setEnabled(enabled);
        return u;
    }

    private LoginRequest request(String username, String password) {
        LoginRequest r = new LoginRequest();
        r.setUsername(username);
        r.setPassword(password);
        return r;
    }

    @Test
    void login_success_returnsTokenAndRole() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user("admin", "ADMIN", true));

        LoginResponse response = authService.login(request("admin", "123456"));

        assertEquals("fake-token", response.getToken());
        assertEquals("ADMIN", response.getRole());
        assertEquals("admin", response.getUsername());
    }

    @Test
    void login_wrongPassword_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user("admin", "ADMIN", true));

        assertThrows(BusinessException.class,
                () -> authService.login(request("admin", "wrong-password")));
    }

    @Test
    void login_unknownUser_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> authService.login(request("ghost", "123456")));
    }

    @Test
    void login_disabledUser_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user("admin", "ADMIN", false));

        assertThrows(BusinessException.class,
                () -> authService.login(request("admin", "123456")));
    }
}
