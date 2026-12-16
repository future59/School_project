package com.evaluation.service;

import com.evaluation.dto.UserCreateRequest;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for UserService with mocked mappers and a real BCrypt encoder. */
class UserServiceTest {

    private UserMapper userMapper;
    private ClassMapper classMapper;
    private UserService service;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        service = new UserService(userMapper, classMapper, passwordEncoder);
    }

    private UserCreateRequest request(String username, String role, Long classId, String password) {
        UserCreateRequest r = new UserCreateRequest();
        r.setUsername(username);
        r.setRealName("Test User");
        r.setRole(role);
        r.setClassId(classId);
        r.setPassword(password);
        return r;
    }

    @Test
    void create_duplicateUsername_throws() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.create(request("stu1", "STUDENT", 1L, "123456")));
    }

    @Test
    void create_studentWithoutClass_throws() {
        assertThrows(BusinessException.class,
                () -> service.create(request("stu9", "STUDENT", null, "123456")));
    }

    @Test
    void create_unknownRole_throws() {
        assertThrows(BusinessException.class,
                () -> service.create(request("boss", "BOSS", 1L, "123456")));
    }

    @Test
    void create_success_hashesPasswordAndDefaultsEnabled() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        ClassInfo classInfo = new ClassInfo();
        classInfo.setId(1L);
        when(classMapper.selectById(1L)).thenReturn(classInfo);

        service.create(request("stu9", "STUDENT", 1L, "123456"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User saved = captor.getValue();
        assertEquals("stu9", saved.getUsername());
        assertEquals("STUDENT", saved.getRole());
        assertEquals(1L, saved.getClassId());
        assertTrue(saved.getEnabled());
        // The hash must not be the plain password and must verify with BCrypt.
        assertNotEquals("123456", saved.getPasswordHash());
        assertTrue(new BCryptPasswordEncoder().matches("123456", saved.getPasswordHash()));
    }
}
