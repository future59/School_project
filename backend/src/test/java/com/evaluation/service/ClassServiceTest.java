package com.evaluation.service;

import com.evaluation.dto.ClassRequest;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Major;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.MajorMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for ClassService with mocked mappers (no database). */
class ClassServiceTest {

    private ClassMapper classMapper;
    private MajorMapper majorMapper;
    private UserMapper userMapper;
    private ClassService service;

    @BeforeEach
    void setUp() {
        classMapper = mock(ClassMapper.class);
        majorMapper = mock(MajorMapper.class);
        userMapper = mock(UserMapper.class);
        service = new ClassService(classMapper, majorMapper, userMapper);
    }

    private User user(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername("u" + id);
        u.setRealName("Name" + id);
        u.setRole(role);
        return u;
    }

    private ClassRequest request(String name, Long majorId, Long advisorId, Long repId) {
        ClassRequest r = new ClassRequest();
        r.setName(name);
        r.setMajorId(majorId);
        r.setAdvisorId(advisorId);
        r.setClassRepId(repId);
        return r;
    }

    @Test
    void create_nonAdvisorAsAdvisor_throws() {
        when(majorMapper.selectById(1L)).thenReturn(new Major());
        when(classMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(9L)).thenReturn(user(9L, "STUDENT"));

        assertThrows(BusinessException.class,
                () -> service.create(request("CS 3", 1L, 9L, null)));
        verify(classMapper, never()).insert(any(ClassInfo.class));
    }

    @Test
    void create_nonRepAsRep_throws() {
        when(majorMapper.selectById(1L)).thenReturn(new Major());
        when(classMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(2L)).thenReturn(user(2L, "ADVISOR"));

        assertThrows(BusinessException.class,
                () -> service.create(request("CS 3", 1L, null, 2L)));
        verify(classMapper, never()).insert(any(ClassInfo.class));
    }

    @Test
    void create_success_insertsWithAssignment() {
        when(majorMapper.selectById(1L)).thenReturn(new Major());
        when(classMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.selectById(2L)).thenReturn(user(2L, "ADVISOR"));
        when(userMapper.selectById(4L)).thenReturn(user(4L, "CLASS_REP"));

        service.create(request("CS 3", 1L, 2L, 4L));

        ArgumentCaptor<ClassInfo> captor = ArgumentCaptor.forClass(ClassInfo.class);
        verify(classMapper).insert(captor.capture());
        assertEquals(2L, captor.getValue().getAdvisorId());
        assertEquals(4L, captor.getValue().getClassRepId());
        assertEquals("CS 3", captor.getValue().getName());
    }

    @Test
    void delete_withStudents_throws() {
        when(classMapper.selectById(1L)).thenReturn(new ClassInfo());
        when(userMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.delete(1L));
        verify(classMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void delete_withoutStudents_deletes() {
        when(classMapper.selectById(1L)).thenReturn(new ClassInfo());
        when(userMapper.selectCount(any())).thenReturn(0L);

        service.delete(1L);

        verify(classMapper).deleteById(1L);
    }
}
