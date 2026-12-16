package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ApplicationRequest;
import com.evaluation.dto.ApplicationResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.Category;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Student side of the application lifecycle:
 * - submit: a new application starts PENDING_FIRST, except a class rep's
 *   OWN application, which skips first review -> PENDING_SECOND
 * - edit + resubmit: only allowed while RETURNED, then back to the same
 *   initial status and points_approved is cleared (it must be confirmed again)
 * - a student can only see and change their own applications; reviewers of
 *   the same class/assigned classes and admins can also view them
 * (Reviewer-side transitions live in ReviewService - the one transition class.)
 */
@Service
public class ApplicationService {

    private final ApplicationMapper applicationMapper;
    private final CategoryMapper categoryMapper;
    private final EvaluationTermMapper termMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final ApplicationAssembler assembler;

    public ApplicationService(ApplicationMapper applicationMapper,
                              CategoryMapper categoryMapper,
                              EvaluationTermMapper termMapper,
                              UserMapper userMapper,
                              ClassMapper classMapper,
                              ApplicationAssembler assembler) {
        this.applicationMapper = applicationMapper;
        this.categoryMapper = categoryMapper;
        this.termMapper = termMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.assembler = assembler;
    }

    public void submit(String username, ApplicationRequest request) {
        User user = requireUser(username);
        EvaluationTerm active = requireActiveTerm();
        requireCategoryInTerm(request.getCategoryId(), active.getId());

        Application app = new Application();
        app.setStudentId(user.getId());
        app.setTermId(active.getId());
        app.setCategoryId(request.getCategoryId());
        app.setTitle(request.getTitle());
        app.setDescription(request.getDescription());
        app.setPointsRequested(request.getPointsRequested());
        app.setStatus(initialStatus(user));
        applicationMapper.insert(app);
    }

    public List<ApplicationResponse> listMine(String username) {
        User user = requireUser(username);
        List<Application> apps = applicationMapper.selectList(new LambdaQueryWrapper<Application>()
                .eq(Application::getStudentId, user.getId())
                .orderByDesc(Application::getId));
        return assembler.assemble(apps);
    }

    public ApplicationResponse get(String username, Long id) {
        User user = requireUser(username);
        Application app = getOrThrow(id);
        requireViewAccess(user, app);
        return assembler.assemble(List.of(app)).get(0);
    }

    public void update(String username, Long id, ApplicationRequest request) {
        User user = requireUser(username);
        Application app = getOrThrow(id);
        if (!app.getStudentId().equals(user.getId())) {
            throw new BusinessException(2402, "Application not found");
        }
        if (!ApplicationStatus.RETURNED.equals(app.getStatus())) {
            throw new BusinessException(2403, "Only returned applications can be edited and resubmitted");
        }
        EvaluationTerm active = requireActiveTerm();
        requireCategoryInTerm(request.getCategoryId(), active.getId());

        LambdaUpdateWrapper<Application> wrapper = new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, id)
                .set(Application::getCategoryId, request.getCategoryId())
                .set(Application::getTitle, request.getTitle())
                .set(Application::getDescription, request.getDescription())
                .set(Application::getPointsRequested, request.getPointsRequested())
                // points_approved is cleared: the new version must be reviewed again
                .set(Application::getPointsApproved, null)
                .set(Application::getStatus, initialStatus(user));
        applicationMapper.update(null, wrapper);
    }

    /** A class rep's own application skips the first review (workflow rule). */
    private String initialStatus(User user) {
        return "CLASS_REP".equals(user.getRole())
                ? ApplicationStatus.PENDING_SECOND
                : ApplicationStatus.PENDING_FIRST;
    }

    private EvaluationTerm requireActiveTerm() {
        EvaluationTerm active = termMapper.selectOne(new LambdaQueryWrapper<EvaluationTerm>()
                .eq(EvaluationTerm::getIsActive, 1));
        if (active == null) {
            throw new BusinessException(2400, "No active evaluation term");
        }
        return active;
    }

    private void requireCategoryInTerm(Long categoryId, Long termId) {
        Category category = categoryMapper.selectById(categoryId);
        if (category == null || !termId.equals(category.getTermId())) {
            throw new BusinessException(2401, "Category not found for the active term");
        }
    }

    private Application getOrThrow(Long id) {
        Application app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BusinessException(2402, "Application not found");
        }
        return app;
    }

    /** Owner, scoped reviewers (AccessScope) or admin may view the application. */
    private void requireViewAccess(User user, Application app) {
        if ("ADMIN".equals(user.getRole()) || app.getStudentId().equals(user.getId())) {
            return;
        }
        User student = userMapper.selectById(app.getStudentId());
        if (student != null && student.getClassId() != null
                && (AccessScope.isClassRepOfStudent(user, student)
                        || AccessScope.isAdvisorOfStudentClass(user, student, classMapper))) {
            return;
        }
        throw new BusinessException(2402, "Application not found");
    }

    private User requireUser(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        return user;
    }
}
