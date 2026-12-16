package com.evaluation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ApplicationRequest;
import com.evaluation.entity.Application;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.AttachmentMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for ApplicationService with mocked mappers (no database). */
class ApplicationServiceTest {

    private ApplicationMapper applicationMapper;
    private AttachmentMapper attachmentMapper;
    private CategoryMapper categoryMapper;
    private EvaluationTermMapper termMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private ApplicationService service;

    @BeforeAll
    static void initMybatisPlus() {
        // Without the Spring context, MyBatis-Plus has no table metadata for
        // the entity - build it once so LambdaUpdateWrapper.getSqlSet() works.
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), Application.class);
    }

    @BeforeEach
    void setUp() {
        applicationMapper = mock(ApplicationMapper.class);
        attachmentMapper = mock(AttachmentMapper.class);
        categoryMapper = mock(CategoryMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        ApplicationAssembler assembler =
                new ApplicationAssembler(categoryMapper, userMapper, classMapper, attachmentMapper);
        service = new ApplicationService(applicationMapper, categoryMapper,
                termMapper, userMapper, classMapper, assembler);
    }

    private User user(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername("u" + id);
        u.setRealName("Name" + id);
        u.setRole(role);
        u.setClassId(1L);
        return u;
    }

    private EvaluationTerm activeTerm() {
        EvaluationTerm t = new EvaluationTerm();
        t.setId(2L);
        t.setAcademicYear("2026-2027");
        t.setSemester(1);
        return t;
    }

    private Category category(Long id, Long termId) {
        Category c = new Category();
        c.setId(id);
        c.setTermId(termId);
        c.setName("Volunteer Service");
        return c;
    }

    private ApplicationRequest request(Long categoryId) {
        ApplicationRequest r = new ApplicationRequest();
        r.setCategoryId(categoryId);
        r.setTitle("Blood donation");
        r.setDescription("Community service");
        r.setPointsRequested(new BigDecimal("3.00"));
        return r;
    }

    private Application app(Long id, Long studentId, String status) {
        Application a = new Application();
        a.setId(id);
        a.setStudentId(studentId);
        a.setTermId(2L);
        a.setCategoryId(1L);
        a.setStatus(status);
        a.setPointsRequested(new BigDecimal("3.00"));
        return a;
    }

    @Test
    void submit_student_setsPendingFirst() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(activeTerm());
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 2L));

        service.submit("stu1", request(1L));

        ArgumentCaptor<Application> captor = ArgumentCaptor.forClass(Application.class);
        verify(applicationMapper).insert(captor.capture());
        assertEquals(ApplicationStatus.PENDING_FIRST, captor.getValue().getStatus());
        assertEquals(6L, captor.getValue().getStudentId());
        assertEquals(2L, captor.getValue().getTermId());
    }

    @Test
    void submit_classRep_skipsFirstReview() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP"));
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(activeTerm());
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 2L));

        service.submit("rep1", request(1L));

        ArgumentCaptor<Application> captor = ArgumentCaptor.forClass(Application.class);
        verify(applicationMapper).insert(captor.capture());
        assertEquals(ApplicationStatus.PENDING_SECOND, captor.getValue().getStatus());
    }

    @Test
    void submit_categoryOfOtherTerm_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(activeTerm());
        when(categoryMapper.selectById(5L)).thenReturn(category(5L, 1L));

        assertThrows(BusinessException.class, () -> service.submit("stu1", request(5L)));
    }

    @Test
    void submit_noActiveTerm_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.submit("stu1", request(1L)));
    }

    @Test
    void update_whenNotReturned_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));

        assertThrows(BusinessException.class, () -> service.update("stu1", 1L, request(1L)));
    }

    @Test
    void update_otherStudentsApplication_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 9L, ApplicationStatus.RETURNED));

        assertThrows(BusinessException.class, () -> service.update("stu1", 1L, request(1L)));
    }

    @Test
    void update_returned_resubmitsAndClearsApprovedPoints() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        Application returned = app(1L, 6L, ApplicationStatus.RETURNED);
        returned.setPointsApproved(new BigDecimal("3.00"));
        when(applicationMapper.selectById(1L)).thenReturn(returned);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(activeTerm());
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 2L));

        service.update("stu1", 1L, request(1L));

        ArgumentCaptor<Wrapper> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(applicationMapper).update(isNull(), captor.capture());
        String sql = captor.getValue().getSqlSet();
        // both the status reset and the cleared approved points must be in the SET clause
        assertTrue(sql.contains("status"));
        assertTrue(sql.contains("points_approved"));
    }

    @Test
    void get_byClassRepOfSameClass_allowed() {
        User rep = user(4L, "CLASS_REP");
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(rep);
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT"));
        when(categoryMapper.selectBatchIds(any())).thenReturn(java.util.List.of());
        when(userMapper.selectBatchIds(any())).thenReturn(java.util.List.of());
        when(attachmentMapper.selectList(any(Wrapper.class))).thenReturn(java.util.List.of());

        com.evaluation.dto.ApplicationResponse response = service.get("rep1", 1L);

        assertEquals(1L, response.getId());
    }

    @Test
    void get_byStranger_throws() {
        User stranger = user(7L, "STUDENT");
        stranger.setClassId(2L);
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(stranger);
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT"));

        assertThrows(BusinessException.class, () -> service.get("stu2", 1L));
    }
}
