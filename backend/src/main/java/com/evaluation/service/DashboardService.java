package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.DashboardResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.Application;
import com.evaluation.entity.Category;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The dashboard numbers (ADMIN / ADVISOR only):
 * - headline counts (students, applications, pending first/second, approved)
 * - applications by status and by category (active term)
 * - average total score per class: advisors see THEIR classes, admins all
 *   (the totals come from ScoreService.classRanking, so the scope checks
 *   and the scoring formula are reused, not duplicated)
 */
@Service
public class DashboardService {

    private final ApplicationMapper applicationMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final ScoreService scoreService;

    public DashboardService(ApplicationMapper applicationMapper,
                            CategoryMapper categoryMapper,
                            UserMapper userMapper,
                            ClassMapper classMapper,
                            ScoreService scoreService) {
        this.applicationMapper = applicationMapper;
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.scoreService = scoreService;
    }

    public DashboardResponse dashboard(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        boolean admin = "ADMIN".equals(user.getRole());

        long studentCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .in(User::getRole, "STUDENT", "CLASS_REP"));
        List<Application> all = applicationMapper.selectList(new LambdaQueryWrapper<>());
        long applicationCount = all.size();
        long pendingFirst = all.stream()
                .filter(a -> ApplicationStatus.PENDING_FIRST.equals(a.getStatus())).count();
        long pendingSecond = all.stream()
                .filter(a -> ApplicationStatus.PENDING_SECOND.equals(a.getStatus())).count();
        long approvedCount = all.stream()
                .filter(a -> ApplicationStatus.APPROVED.equals(a.getStatus())).count();

        Map<String, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(Application::getStatus, Collectors.counting()));
        List<DashboardResponse.StatusCount> statusCounts = byStatus.entrySet().stream()
                .map(e -> new DashboardResponse.StatusCount(e.getKey(), e.getValue()))
                .toList();

        Map<Long, String> categoryNames = categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        List<DashboardResponse.CategoryCount> categoryCounts = all.stream()
                .collect(Collectors.groupingBy(Application::getCategoryId, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new DashboardResponse.CategoryCount(
                        categoryNames.getOrDefault(e.getKey(), "?"), e.getValue()))
                .toList();

        // Advisor sees only their classes; admin sees all (scope rule).
        List<ClassInfo> classes = admin
                ? classMapper.selectList(new LambdaQueryWrapper<ClassInfo>().orderByAsc(ClassInfo::getId))
                : classMapper.selectList(new LambdaQueryWrapper<ClassInfo>()
                        .eq(ClassInfo::getAdvisorId, user.getId())
                        .orderByAsc(ClassInfo::getId));
        List<DashboardResponse.ClassAverage> averages = new ArrayList<>();
        for (ClassInfo c : classes) {
            List<ScoreRow> ranking = scoreService.classRanking(username, c.getId());
            BigDecimal average = ranking.isEmpty() ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : ranking.stream()
                            .map(ScoreRow::getTotal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(BigDecimal.valueOf(ranking.size()), 2, RoundingMode.HALF_UP);
            averages.add(new DashboardResponse.ClassAverage(c.getId(), c.getName(), average));
        }

        return new DashboardResponse(studentCount, applicationCount,
                pendingFirst, pendingSecond, approvedCount,
                statusCounts, categoryCounts, averages);
    }
}
