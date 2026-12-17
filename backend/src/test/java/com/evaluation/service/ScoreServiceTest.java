package com.evaluation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.Application;
import com.evaluation.entity.BaseScore;
import com.evaluation.entity.Category;
import com.evaluation.entity.Deduction;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.BaseScoreMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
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
 * Unit tests for the score formula and the D3 ranking tie-break.
 * The mock returns whatever list it is given - the status=APPROVED filtering
 * happens inside the REAL SQL query, so the tests capture the wrapper and
 * prove the filter is there, then feed only APPROVED rows.
 */
class ScoreServiceTest {

    private ApplicationMapper applicationMapper;
    private CategoryMapper categoryMapper;
    private EvaluationTermMapper termMapper;
    private UserMapper userMapper;
    private BaseScoreMapper baseScoreMapper;
    private DeductionMapper deductionMapper;
    private ClassMapper classMapper;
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
        baseScoreMapper = mock(BaseScoreMapper.class);
        deductionMapper = mock(DeductionMapper.class);
        classMapper = mock(ClassMapper.class);
        service = new ScoreService(applicationMapper, categoryMapper, termMapper,
                userMapper, baseScoreMapper, deductionMapper, classMapper);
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

    private BaseScore base(String score) {
        BaseScore b = new BaseScore();
        b.setStudentId(6L);
        b.setTermId(2L);
        b.setScore(new BigDecimal(score));
        return b;
    }

    private Deduction deduction(String amount) {
        Deduction d = new Deduction();
        d.setStudentId(6L);
        d.setTermId(2L);
        d.setAmount(new BigDecimal(amount));
        return d;
    }

    @Test
    void approvedPoints_areSummedThenCapped_thenWeighted() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user());
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                category(1L, "10.00", "0.5000")));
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

    @Test
    void total_includesBaseScore_andSubtractsDeductions() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user());
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                category(1L, "10.00", "0.5000")));
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                app(1L, 1L, "4.00")));
        when(baseScoreMapper.selectOne(any(Wrapper.class))).thenReturn(base("85.50"));
        when(deductionMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                deduction("1.00"), deduction("1.50")));

        ScoreResponse response = service.myScore("stu1");

        // 85.50 + (4 x 0.5 = 2.00) - 2.50 = 85.00
        assertEquals(0, new BigDecimal("85.00").compareTo(response.getTotal()));
        assertEquals(0, new BigDecimal("85.50").compareTo(response.getBaseScore()));
        assertEquals(0, new BigDecimal("2.50").compareTo(response.getDeductions()));
    }

    // ------------------------------------------------------- scoreForStudent

    @Test
    void scoreForStudent_byAdvisorOfTheClass_allowed() {
        User advisor = new User();
        advisor.setId(2L);
        advisor.setUsername("advisor1");
        advisor.setRole("ADVISOR");
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor);
        User student = user();
        student.setClassId(1L);
        when(userMapper.selectById(6L)).thenReturn(student);
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        ScoreResponse response = service.scoreForStudent("advisor1", 6L);

        assertEquals(0, new BigDecimal("0.00").compareTo(response.getTotal()));
    }

    @Test
    void scoreForStudent_byStranger_throws() {
        User stranger = user();
        stranger.setId(7L);
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(stranger);
        when(userMapper.selectById(6L)).thenReturn(user());
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        org.junit.jupiter.api.Assertions.assertThrows(
                com.evaluation.exception.BusinessException.class,
                () -> service.scoreForStudent("stu2", 6L));
    }

    // ------------------------------------------------------------- D3 ranking

    private ScoreService.StudentTotals totals(User student, String base, String bonus,
                                              String deductions) {
        BigDecimal total = new BigDecimal(base).add(new BigDecimal(bonus))
                .subtract(new BigDecimal(deductions));
        return new ScoreService.StudentTotals(student, new BigDecimal(base),
                new BigDecimal(bonus), new BigDecimal(deductions), total);
    }

    private User student(Long id, String studentNo) {
        User u = new User();
        u.setId(id);
        u.setStudentNo(studentNo);
        u.setRealName("S" + id);
        return u;
    }

    @Test
    void ranking_sortsByTotalDesc_thenBaseDesc_thenDeductionsAsc_thenStudentNoAsc() {
        // Same total: higher base first. Same total+base: fewer deductions first.
        // Same everything: smaller student number first. Ranks are 1,2,3,...
        List<ScoreService.StudentTotals> input = List.of(
                totals(student(3L, "20230003"), "90.00", "10.00", "0.00"),  // total 100
                totals(student(1L, "20230001"), "85.00", "15.00", "0.00"),  // total 100
                totals(student(2L, "20230002"), "85.00", "15.00", "5.00"),  // total 95
                totals(student(4L, "20230004"), "80.00", "10.00", "0.00")); // total 90

        List<ScoreRow> rows = ScoreService.rank(input);

        assertEquals(4, rows.size());
        // student 3 (base 90) beats student 1 (base 85) on the same total
        assertEquals(1, rows.get(0).getRank());
        assertEquals(3L, rows.get(0).getStudentId());
        assertEquals(2, rows.get(1).getRank());
        assertEquals(1L, rows.get(1).getStudentId());
        assertEquals(3, rows.get(2).getRank());
        assertEquals(2L, rows.get(2).getStudentId());
        assertEquals(4, rows.get(3).getRank());
        assertEquals(4L, rows.get(3).getStudentId());
    }

    @Test
    void ranking_sameTotalSameBaseAndDeductions_ordersByStudentNo() {
        List<ScoreService.StudentTotals> input = List.of(
                totals(student(2L, "20230002"), "85.00", "10.00", "0.00"),
                totals(student(1L, "20230001"), "85.00", "10.00", "0.00"));

        List<ScoreRow> rows = ScoreService.rank(input);

        assertEquals(1L, rows.get(0).getStudentId(), "smaller student number ranks first");
        assertEquals(1, rows.get(0).getRank());
        assertEquals(2, rows.get(1).getRank());
    }
}
