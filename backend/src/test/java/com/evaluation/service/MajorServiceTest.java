package com.evaluation.service;

import com.evaluation.dto.MajorRequest;
import com.evaluation.entity.Major;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.MajorMapper;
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

/** Unit tests for MajorService with mocked mappers (no database). */
class MajorServiceTest {

    private MajorMapper majorMapper;
    private ClassMapper classMapper;
    private MajorService service;

    @BeforeEach
    void setUp() {
        majorMapper = mock(MajorMapper.class);
        classMapper = mock(ClassMapper.class);
        service = new MajorService(majorMapper, classMapper);
    }

    private MajorRequest request(String name, String code) {
        MajorRequest r = new MajorRequest();
        r.setName(name);
        r.setCode(code);
        return r;
    }

    @Test
    void create_duplicateNameOrCode_throws() {
        when(majorMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.create(request("CS", "AI")));
        verify(majorMapper, never()).insert(any(Major.class));
    }

    @Test
    void create_success_inserts() {
        when(majorMapper.selectCount(any())).thenReturn(0L);

        service.create(request("Artificial Intelligence", "AI"));

        ArgumentCaptor<Major> captor = ArgumentCaptor.forClass(Major.class);
        verify(majorMapper).insert(captor.capture());
        assertEquals("Artificial Intelligence", captor.getValue().getName());
        assertEquals("AI", captor.getValue().getCode());
    }

    @Test
    void delete_withClasses_throws() {
        when(majorMapper.selectById(1L)).thenReturn(new Major());
        when(classMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.delete(1L));
        verify(majorMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void delete_withoutClasses_deletes() {
        when(majorMapper.selectById(1L)).thenReturn(new Major());
        when(classMapper.selectCount(any())).thenReturn(0L);

        service.delete(1L);

        verify(majorMapper).deleteById(1L);
    }
}
