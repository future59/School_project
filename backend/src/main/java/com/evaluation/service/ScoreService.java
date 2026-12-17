package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.CategoryContribution;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.Application;
import com.evaluation.entity.BaseScore;
import com.evaluation.entity.Category;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Deduction;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.BaseScoreMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The full score formula (design doc 01-er-diagram):
 *   total = base score
 *         + sum per category: min( sum(approved points), category cap ) x weight
 *         - deductions
 * Only APPROVED applications of the active term count (D2); all arithmetic
 * BigDecimal scale 2 HALF_UP (D11).
 * Rankings by class and by major with the D3 tie-break:
 * total DESC, base DESC, deductions ASC, student number ASC,
 * sequential ranks 1, 2, 3, ...
 */
@Service
public class ScoreService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final ApplicationMapper applicationMapper;
    private final CategoryMapper categoryMapper;
    private final EvaluationTermMapper termMapper;
    private final UserMapper userMapper;
    private final BaseScoreMapper baseScoreMapper;
    private final DeductionMapper deductionMapper;
    private final ClassMapper classMapper;

    public ScoreService(ApplicationMapper applicationMapper,
                        CategoryMapper categoryMapper,
                        EvaluationTermMapper termMapper,
                        UserMapper userMapper,
                        BaseScoreMapper baseScoreMapper,
                        DeductionMapper deductionMapper,
                        ClassMapper classMapper) {
        this.applicationMapper = applicationMapper;
        this.categoryMapper = categoryMapper;
        this.termMapper = termMapper;
        this.userMapper = userMapper;
        this.baseScoreMapper = baseScoreMapper;
        this.deductionMapper = deductionMapper;
        this.classMapper = classMapper;
    }

    // ------------------------------------------------------------------- mine

    public ScoreResponse myScore(String username) {
        User user = requireUser(username);
        return scoreOf(user);
    }

    /**
     * Any student's score for the active term, used by the individual
     * report export. Allowed: the student themselves, the advisor of the
     * student's class, or an admin.
     */
    public ScoreResponse scoreForStudent(String username, Long studentId) {
        User requester = requireUser(username);
        User student = userMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException(2202, "User not found");
        }
        boolean allowed = "ADMIN".equals(requester.getRole())
                || requester.getId().equals(studentId)
                || AccessScope.isAdvisorOfStudentClass(requester, student, classMapper);
        if (!allowed) {
            throw new BusinessException(2603, "You can only see the score of your own students");
        }
        return scoreOf(student);
    }

    private ScoreResponse scoreOf(User user) {
        EvaluationTerm active = requireActiveTerm();
        List<Category> categories = categoriesOf(active.getId());
        ContributionsResult bonus = computeContributions(user.getId(), active.getId(), categories);
        BigDecimal base = baseOf(user.getId(), active.getId());
        BigDecimal deductions = deductionsOf(user.getId(), active.getId());
        BigDecimal total = base.add(bonus.bonus()).subtract(deductions)
                .setScale(2, RoundingMode.HALF_UP);
        return new ScoreResponse(base, deductions, bonus.contributions(), total);
    }

    // --------------------------------------------------------------- rankings

    public List<ScoreRow> classRanking(String username, Long classId) {
        User user = requireUser(username);
        boolean allowed = "ADMIN".equals(user.getRole())
                || AccessScope.isAdvisorOfClass(user, classId, classMapper)
                || ("CLASS_REP".equals(user.getRole()) && classId.equals(user.getClassId()));
        if (!allowed) {
            throw new BusinessException(2603, "You can only see rankings of your own class");
        }
        return rankingFor(List.of(classId));
    }

    public List<ScoreRow> majorRanking(String username, Long majorId) {
        User user = requireUser(username);
        List<Long> classIds = classMapper.selectList(new LambdaQueryWrapper<ClassInfo>()
                        .eq(ClassInfo::getMajorId, majorId))
                .stream().map(ClassInfo::getId).toList();
        boolean allowed = "ADMIN".equals(user.getRole())
                || ("ADVISOR".equals(user.getRole()) && classIds.stream()
                        .anyMatch(id -> AccessScope.isAdvisorOfClass(user, id, classMapper)));
        if (!allowed) {
            throw new BusinessException(2603, "You can only see rankings of majors you advise");
        }
        return rankingFor(classIds);
    }

    private List<ScoreRow> rankingFor(List<Long> classIds) {
        EvaluationTerm active = requireActiveTerm();
        if (classIds.isEmpty()) {
            return List.of();
        }
        List<User> students = userMapper.selectList(new LambdaQueryWrapper<User>()
                .in(User::getClassId, classIds)
                .and(w -> w.eq(User::getRole, "STUDENT").or().eq(User::getRole, "CLASS_REP")));
        if (students.isEmpty()) {
            return List.of();
        }
        List<Category> categories = categoriesOf(active.getId());
        List<StudentTotals> totals = new ArrayList<>();
        for (User student : students) {
            ContributionsResult bonus = computeContributions(student.getId(), active.getId(), categories);
            BigDecimal base = baseOf(student.getId(), active.getId());
            BigDecimal deductions = deductionsOf(student.getId(), active.getId());
            BigDecimal total = base.add(bonus.bonus()).subtract(deductions)
                    .setScale(2, RoundingMode.HALF_UP);
            totals.add(new StudentTotals(student, base, bonus.bonus(), deductions, total));
        }
        return rank(totals);
    }

    /**
     * D3: sort total DESC, base DESC, deductions ASC, student number ASC,
     * then give sequential ranks. Package-private so the tie-break can be
     * unit-tested without any database. Sorts a COPY - the caller's list
     * is left untouched.
     */
    static List<ScoreRow> rank(List<StudentTotals> totals) {
        List<StudentTotals> sorted = new ArrayList<>(totals);
        sorted.sort(Comparator.comparing(StudentTotals::total).reversed()
                .thenComparing(Comparator.comparing(StudentTotals::base).reversed())
                .thenComparing(StudentTotals::deductions)
                .thenComparing(t -> t.student().getStudentNo() == null ? "" : t.student().getStudentNo()));
        List<ScoreRow> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            StudentTotals t = sorted.get(i);
            rows.add(new ScoreRow(i + 1, t.student().getId(), t.student().getStudentNo(),
                    t.student().getRealName(), t.base(), t.bonus(), t.deductions(), t.total()));
        }
        return rows;
    }

    // ---------------------------------------------------------------- helpers

    private ContributionsResult computeContributions(Long studentId, Long termId,
                                                    List<Category> categories) {
        List<Application> approved = applicationMapper.selectList(
                new LambdaQueryWrapper<Application>()
                        .eq(Application::getStudentId, studentId)
                        .eq(Application::getTermId, termId)
                        .eq(Application::getStatus, ApplicationStatus.APPROVED));
        Map<Long, List<Application>> byCategory = approved.stream()
                .collect(Collectors.groupingBy(Application::getCategoryId));

        BigDecimal bonus = ZERO;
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
            bonus = bonus.add(contribution).setScale(2, RoundingMode.HALF_UP);
            contributions.add(new CategoryContribution(category.getId(), category.getName(),
                    approvedPoints, category.getPointsCap(), category.getWeight(), contribution));
        }
        return new ContributionsResult(bonus, contributions);
    }

    private BigDecimal baseOf(Long studentId, Long termId) {
        BaseScore base = baseScoreMapper.selectOne(new LambdaQueryWrapper<BaseScore>()
                .eq(BaseScore::getStudentId, studentId)
                .eq(BaseScore::getTermId, termId));
        return base == null || base.getScore() == null
                ? ZERO : base.getScore().setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal deductionsOf(Long studentId, Long termId) {
        List<Deduction> deductions = deductionMapper.selectList(new LambdaQueryWrapper<Deduction>()
                .eq(Deduction::getStudentId, studentId)
                .eq(Deduction::getTermId, termId));
        return deductions.stream()
                .map(Deduction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<Category> categoriesOf(Long termId) {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getTermId, termId)
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId));
    }

    private EvaluationTerm requireActiveTerm() {
        EvaluationTerm active = termMapper.selectOne(new LambdaQueryWrapper<EvaluationTerm>()
                .eq(EvaluationTerm::getIsActive, 1));
        if (active == null) {
            throw new BusinessException(2400, "No active evaluation term");
        }
        return active;
    }

    private User requireUser(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        return user;
    }

    /** One student's computed totals before ranking. */
    record StudentTotals(User student, BigDecimal base, BigDecimal bonus,
                         BigDecimal deductions, BigDecimal total) {
    }

    /** The category breakdown plus the summed bonus. */
    private record ContributionsResult(BigDecimal bonus, List<CategoryContribution> contributions) {
    }
}
