package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.CategoryContribution;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The score formula (design doc 01-er-diagram):
 *   total = base score
 *         + sum per category: min( sum(approved points), category cap ) x weight
 *         - deductions
 * MVP version: only APPROVED applications of the active term count; base
 * score and deductions are 0 until Stage 8. All arithmetic BigDecimal,
 * scale 2, HALF_UP (D11).
 */
@Service
public class ScoreService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final ApplicationMapper applicationMapper;
    private final CategoryMapper categoryMapper;
    private final EvaluationTermMapper termMapper;
    private final UserMapper userMapper;

    public ScoreService(ApplicationMapper applicationMapper,
                        CategoryMapper categoryMapper,
                        EvaluationTermMapper termMapper,
                        UserMapper userMapper) {
        this.applicationMapper = applicationMapper;
        this.categoryMapper = categoryMapper;
        this.termMapper = termMapper;
        this.userMapper = userMapper;
    }

    public ScoreResponse myScore(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        EvaluationTerm active = termMapper.selectOne(new LambdaQueryWrapper<EvaluationTerm>()
                .eq(EvaluationTerm::getIsActive, 1));
        if (active == null) {
            throw new BusinessException(2400, "No active evaluation term");
        }

        // Only APPROVED applications of the active term count.
        List<Application> approved = applicationMapper.selectList(
                new LambdaQueryWrapper<Application>()
                        .eq(Application::getStudentId, user.getId())
                        .eq(Application::getTermId, active.getId())
                        .eq(Application::getStatus, ApplicationStatus.APPROVED));
        Map<Long, List<Application>> byCategory = approved.stream()
                .collect(Collectors.groupingBy(Application::getCategoryId));

        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getTermId, active.getId())
                        .orderByAsc(Category::getSortOrder)
                        .orderByAsc(Category::getId));

        BigDecimal total = ZERO;
        List<CategoryContribution> contributions = new ArrayList<>();
        for (Category category : categories) {
            BigDecimal approvedPoints = byCategory.getOrDefault(category.getId(), List.of())
                    .stream()
                    .map(a -> a.getPointsApproved() == null ? ZERO : a.getPointsApproved())
                    .reduce(ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);
            // D2: cap the SUM of the category's approved points, not each application
            BigDecimal capped = approvedPoints.min(category.getPointsCap());
            BigDecimal contribution = capped.multiply(category.getWeight())
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(contribution).setScale(2, RoundingMode.HALF_UP);
            contributions.add(new CategoryContribution(category.getId(), category.getName(),
                    approvedPoints, category.getPointsCap(), category.getWeight(), contribution));
        }
        return new ScoreResponse(ZERO, ZERO, contributions, total);
    }
}
