package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.LoginRequest;
import com.evaluation.dto.LoginResponse;
import com.evaluation.dto.UserInfoResponse;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.UserMapper;
import com.evaluation.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Login and current-user logic. Passwords are checked with BCrypt against
 * the hash stored in the database - the plain password never travels further
 * than this method.
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        // Same message for "no such user" and "wrong password" so nobody can
        // probe which usernames exist.
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(1001, "Wrong username or password");
        }
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(1002, "This account is disabled");
        }
        String token = jwtUtil.createToken(user.getUsername(), user.getRole());
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getRealName(), user.getRole());
    }

    public UserInfoResponse getMe(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(1001, "User no longer exists");
        }
        return new UserInfoResponse(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getStudentNo(), user.getClassId());
    }
}
