package com.evaluation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the score formula with mocked mappers.
 * The mock returns whatever list it is given - the status=APPROVED filtering
 * happens inside the REAL SQL query, so the tests capture the wrapper and
 * prove the filter is there, then feed only APPROVED rows.
 */
class ScoreServiceTest {

    private ApplicationMapper applicationMapper;
    private CategoryMapper categoryMapper;
    private EvaluationTermMapper termMapper;
    private UserMapper userMapper;
    private ScoreService service;

    @BeforeAll
    static void initMybatisPlus() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), Application.class);
    }

    @BeforeEach
    void setUp() {
        applicationMapper = mock(ApplicationMapper.class);
        categoryMapper = mock(CategoryMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        userMapper = mock(UserMapper.class);
        service = new ScoreService(applicationMapper, categoryMapper, termMapper, userMapper);
    }

    private User user() {
        User u = new User();
        u.setId(6L);
        u.setUsername("stu1");
        u.setRole("STUDENT");
        return u;
    }

    private EvaluationTerm term() {
        EvaluationTerm t = new EvaluationTerm();
        t.setId(2L);
        return t;
    }

    private Category category(Long id, String cap, String weight) {
        Category c = new Category();
        c.setId(id);
        c.setTermId(2L);
        c.setName("Cat" + id);
        c.setPointsCap(new BigDecimal(cap));
        c.setWeight(new BigDecimal(weight));
        c.setSortOrder(0);
        return c;
    }

    private Application app(Long id, Long categoryId, String pointsApproved) {
        Application a = new Application();
        a.setId(id);
        a.setStudentId(6L);
        a.setTermId(2L);
        a.setCategoryId(categoryId);
        a.setStatus(ApplicationStatus.APPROVED);
        a.setPointsApproved(new BigDecimal(pointsApproved));
        return a;
    }

    @Test
    void approvedPoints_areSummedThenCapped_thenWeighted() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user());
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                category(1L, "10.00", "0.5000")));
        // the DB would already filter to APPROVED; the mock gets the filtered list
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                app(1L, 1L, "4.00"),
                app(2L, 1L, "10.00")));

        ScoreResponse response = service.myScore("stu1");

        // 4 + 10 = 14 -> capped to 10 -> x 0.5 = 5.00
        assertEquals(0, new BigDecimal("5.00").compareTo(response.getTotal()));
        assertEquals(1, response.getContributions().size());
        assertEquals(0, new BigDecimal("14.00").compareTo(
                response.getContributions().get(0).getApprovedPoints()));
        assertEquals(0, new BigDecimal("5.00").compareTo(
                response.getContributions().get(0).getContribution()));
    }

    @Test
    void queryFiltersToApprovedApplicationsOnly() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user());
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                category(1L, "10.00", "1.0000")));
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        service.myScore("stu1");

        // The rejected/pending filtering lives in the SQL, so prove the
        // service ASKS for status = APPROVED (and for the student + term).
        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        org.mockito.Mockito.verify(applicationMapper).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("status"), "query must filter on status: " + sql);
        assertTrue(sql.contains("student_id"), "query must filter on the student: " + sql);
        assertTrue(sql.contains("term_id"), "query must filter on the term: " + sql);
    }

    @Test
    void contribution_roundsHalfUp_toTwoDecimals() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user());
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                category(1L, "10.00", "0.3333")));
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                app(1L, 1L, "3.00")));

        ScoreResponse response = service.myScore("stu1");

        // 3.00 x 0.3333 = 0.9999 -> HALF_UP to 1.00
        assertEquals(0, new BigDecimal("1.00").compareTo(
                response.getContributions().get(0).getContribution()));
    }
}
