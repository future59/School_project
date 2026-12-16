package com.evaluation.service;

import com.evaluation.dto.CategoryRequest;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for CategoryService with mocked mappers (no database). */
class CategoryServiceTest {

    private CategoryMapper categoryMapper;
    private EvaluationTermMapper termMapper;
    private CategoryService service;

    @BeforeEach
    void setUp() {
        categoryMapper = mock(CategoryMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        service = new CategoryService(categoryMapper, termMapper);
    }

    private EvaluationTerm term(Long id) {
        EvaluationTerm t = new EvaluationTerm();
        t.setId(id);
        t.setAcademicYear("2026-2027");
        t.setSemester(1);
        return t;
    }

    private CategoryRequest request(String name, String cap, String weight) {
        CategoryRequest r = new CategoryRequest();
        r.setTermId(2L);
        r.setName(name);
        r.setPointsCap(new BigDecimal(cap));
        r.setWeight(new BigDecimal(weight));
        return r;
    }

    @Test
    void create_unknownTerm_throws() {
        when(termMapper.selectById(2L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> service.create(request("Research Output", "20", "1")));
        verify(categoryMapper, never()).insert(any(Category.class));
    }

    @Test
    void create_duplicateNameInTerm_throws() {
        when(termMapper.selectById(2L)).thenReturn(term(2L));
        when(categoryMapper.selectCount(any())).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.create(request("Volunteer Service", "10", "0.5")));
        verify(categoryMapper, never()).insert(any(Category.class));
    }

    @Test
    void create_success_insertsWithDefaultSortOrder() {
        when(termMapper.selectById(2L)).thenReturn(term(2L));
        when(categoryMapper.selectCount(any())).thenReturn(0L);

        service.create(request("Research Output", "20.00", "1.0000"));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).insert(captor.capture());
        Category saved = captor.getValue();
        assertEquals("Research Output", saved.getName());
        assertEquals(2L, saved.getTermId());
        assertEquals(new BigDecimal("20.00"), saved.getPointsCap());
        assertEquals(new BigDecimal("1.0000"), saved.getWeight());
        assertEquals(0, saved.getSortOrder());
    }

    @Test
    void delete_withApplications_throws() {
        when(categoryMapper.selectById(1L)).thenReturn(new Category());
        when(categoryMapper.countApplications(1L)).thenReturn(2L);

        assertThrows(BusinessException.class, () -> service.delete(1L));
        verify(categoryMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void delete_withoutApplications_deletes() {
        when(categoryMapper.selectById(1L)).thenReturn(new Category());
        when(categoryMapper.countApplications(1L)).thenReturn(0L);

        service.delete(1L);

        verify(categoryMapper).deleteById(1L);
    }
}
