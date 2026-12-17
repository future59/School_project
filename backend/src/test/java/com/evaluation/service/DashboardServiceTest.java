package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.DashboardResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.Application;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Unit tests for DashboardService with mocked mappers (no database). */
class DashboardServiceTest {

    private ApplicationMapper applicationMapper;
    private CategoryMapper categoryMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private ScoreService scoreService;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        applicationMapper = mock(ApplicationMapper.class);
        categoryMapper = mock(CategoryMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        scoreService = mock(ScoreService.class);
        service = new DashboardService(applicationMapper, categoryMapper,
                userMapper, classMapper, scoreService);
    }

    private User user(String role) {
        User u = new User();
        u.setId(2L);
        u.setUsername("advisor1");
        u.setRole(role);
        return u;
    }

    private Application app(Long id, String status, Long categoryId) {
        Application a = new Application();
        a.setId(id);
        a.setStatus(status);
        a.setCategoryId(categoryId);
        return a;
    }

    private ClassInfo classInfo(Long id, String name) {
        ClassInfo c = new ClassInfo();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private ScoreRow row(String total) {
        return new ScoreRow(1, 1L, "20230101", "S", new BigDecimal("0"),
                new BigDecimal("0"), new BigDecimal("0"), new BigDecimal(total));
    }

    @Test
    void dashboard_countsAndGroups() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user("ADMIN"));
        when(userMapper.selectCount(any(Wrapper.class))).thenReturn(3L);
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                app(1L, ApplicationStatus.APPROVED, 1L),
                app(2L, ApplicationStatus.APPROVED, 1L),
                app(3L, ApplicationStatus.PENDING_SECOND, 2L)));
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(classMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        DashboardResponse d = service.dashboard("admin");

        assertEquals(3, d.getApplicationCount());
        assertEquals(2, d.getApprovedCount());
        assertEquals(1, d.getPendingSecond());
        assertEquals(0, d.getPendingFirst());
        assertEquals(2, d.getByStatus().size());
        assertEquals(2, d.getByCategory().size()); // apps in categories 1 and 2
    }

    @Test
    void advisor_seesOnlyOwnClasses_averageComputed() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user("ADVISOR"));
        when(userMapper.selectCount(any(Wrapper.class))).thenReturn(2L);
        when(applicationMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(categoryMapper.selectList(any(Wrapper.class))).thenReturn(List.of());
        when(classMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                classInfo(1L, "CS Class 1"), classInfo(2L, "CS Class 2")));
        when(scoreService.classRanking("advisor1", 1L)).thenReturn(List.of(
                row("98.00"), row("90.00")));
        when(scoreService.classRanking("advisor1", 2L)).thenReturn(List.of());

        DashboardResponse d = service.dashboard("advisor1");

        assertEquals(2, d.getClassAverages().size());
        // (98 + 90) / 2 = 94.00
        assertEquals(0, new BigDecimal("94.00").compareTo(d.getClassAverages().get(0).getAverage()));
        assertEquals(0, new BigDecimal("0.00").compareTo(d.getClassAverages().get(1).getAverage()));
    }
}
