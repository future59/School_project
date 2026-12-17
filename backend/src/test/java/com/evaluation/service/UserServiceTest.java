package com.evaluation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.dto.UserCreateRequest;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for UserService with mocked mappers and a real BCrypt encoder. */
class UserServiceTest {

    private UserMapper userMapper;
    private ClassMapper classMapper;
    private UserService service;

    @BeforeAll
    static void initMybatisPlus() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), User.class);
    }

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

    @Test
    void update_disablingOwnAccount_throws() {
        User requester = new User();
        requester.setId(6L);
        requester.setUsername("stu1");
        requester.setRole("STUDENT");
        when(userMapper.selectOne(any())).thenReturn(requester);
        when(userMapper.selectById(6L)).thenReturn(requester);

        com.evaluation.dto.UserUpdateRequest update = new com.evaluation.dto.UserUpdateRequest();
        update.setRealName("Li Hua");
        update.setRole("STUDENT");
        update.setClassId(1L);
        update.setEnabled(false);

        assertThrows(BusinessException.class,
                () -> service.update("stu1", 6L, update));
        verify(userMapper, never()).update(any(), any());
    }

    @Test
    void update_anotherUser_isAllowed() {
        User requester = new User();
        requester.setId(1L);
        requester.setUsername("admin");
        requester.setRole("ADMIN");
        when(userMapper.selectOne(any())).thenReturn(requester);
        User target = new User();
        target.setId(6L);
        target.setUsername("stu1");
        target.setRole("STUDENT");
        when(userMapper.selectById(6L)).thenReturn(target);
        when(classMapper.selectById(1L)).thenReturn(new ClassInfo());

        com.evaluation.dto.UserUpdateRequest update = new com.evaluation.dto.UserUpdateRequest();
        update.setRealName("Li Hua");
        update.setRole("STUDENT");
        update.setClassId(1L);
        update.setEnabled(false);

        service.update("admin", 6L, update);

        verify(userMapper).update(any(), any());
    }
}
