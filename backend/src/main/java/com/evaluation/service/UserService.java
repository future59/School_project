package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.dto.ResetPasswordRequest;
import com.evaluation.dto.UserCreateRequest;
import com.evaluation.dto.UserResponse;
import com.evaluation.dto.UserUpdateRequest;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * User management (ADMIN only at the controller level).
 * Business rules:
 * - username unique, role one of the four known roles
 * - STUDENT / CLASS_REP must belong to a class; ADMIN / ADVISOR cannot
 * - passwords are BCrypt-hashed here and never stored or returned plain
 * - users are disabled instead of deleted (their history stays intact)
 */
@Service
public class UserService {

    private static final Set<String> ROLES = Set.of("STUDENT", "CLASS_REP", "ADVISOR", "ADMIN");
    private static final Set<String> CLASS_ROLES = Set.of("STUDENT", "CLASS_REP");

    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, ClassMapper classMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> list(String role) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>().orderByAsc(User::getId);
        if (role != null && !role.isBlank()) {
            wrapper.eq(User::getRole, role);
        }
        List<User> users = userMapper.selectList(wrapper);
        if (users.isEmpty()) {
            return List.of();
        }
        Set<Long> classIds = users.stream()
                .map(User::getClassId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> classNames = classIds.isEmpty() ? Map.of()
                : classMapper.selectBatchIds(classIds).stream()
                        .collect(Collectors.toMap(ClassInfo::getId, ClassInfo::getName));
        return users.stream()
                .map(u -> new UserResponse(u.getId(), u.getUsername(), u.getRealName(), u.getRole(),
                        u.getStudentNo(), u.getClassId(),
                        u.getClassId() == null ? null : classNames.get(u.getClassId()),
                        u.getEnabled()))
                .toList();
    }

    public void create(UserCreateRequest request) {
        validateRole(request.getRole());
        validateClass(request.getRole(), request.getClassId());
        ensureUsernameFree(request.getUsername());
        ensureStudentNoUnique(request.getStudentNo(), null);

        User user = new User();
        user.setUsername(request.getUsername());
        user.setRealName(request.getRealName());
        user.setRole(request.getRole());
        user.setStudentNo(request.getStudentNo());
        user.setClassId(request.getClassId());
        user.setEnabled(true);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        userMapper.insert(user);
    }

    public void update(String username, Long id, UserUpdateRequest request) {
        User requester = requireUser(username);
        getOrThrow(id);
        // Security pass (Stage 10): nobody may disable their own account -
        // otherwise the last admin could lock the whole system.
        if (requester.getId().equals(id) && !Boolean.TRUE.equals(request.getEnabled())) {
            throw new BusinessException(2604, "You cannot disable your own account");
        }
        validateRole(request.getRole());
        validateClass(request.getRole(), request.getClassId());
        ensureStudentNoUnique(request.getStudentNo(), id);

        // updateById would SKIP null fields (e.g. removing a student from a
        // class). Set every column explicitly instead.
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, id)
                .set(User::getRealName, request.getRealName())
                .set(User::getRole, request.getRole())
                .set(User::getStudentNo, request.getStudentNo())
                .set(User::getClassId, request.getClassId())
                .set(User::getEnabled, request.getEnabled());
        userMapper.update(null, wrapper);
    }

    public void resetPassword(Long id, ResetPasswordRequest request) {
        getOrThrow(id);
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, id)
                .set(User::getPasswordHash, passwordEncoder.encode(request.getPassword()));
        userMapper.update(null, wrapper);
    }

    private User getOrThrow(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        return user;
    }

    private User requireUser(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        return user;
    }

    private void validateRole(String role) {
        if (!ROLES.contains(role)) {
            throw new BusinessException(2203, "Unknown role: " + role);
        }
    }

    private void validateClass(String role, Long classId) {
        if (CLASS_ROLES.contains(role) && classId == null) {
            throw new BusinessException(2204, "Students and class reps must belong to a class");
        }
        if (!CLASS_ROLES.contains(role) && classId != null) {
            throw new BusinessException(2205, "Advisors and admins cannot belong to a class");
        }
        if (classId != null && classMapper.selectById(classId) == null) {
            throw new BusinessException(2102, "Class not found");
        }
    }

    private void ensureUsernameFree(String username) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)) > 0) {
            throw new BusinessException(2201, "Username already exists");
        }
    }

    private void ensureStudentNoUnique(String studentNo, Long selfId) {
        if (studentNo == null || studentNo.isBlank()) {
            return;
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getStudentNo, studentNo);
        if (selfId != null) {
            wrapper.ne(User::getId, selfId);
        }
        if (userMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(2206, "Student number already exists");
        }
    }
}
