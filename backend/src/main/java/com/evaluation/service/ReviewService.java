package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ApplicationResponse;
import com.evaluation.dto.ReviewRecordResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.ReviewRecord;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.ReviewRecordMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ALL review transitions live here (the workflow rule "put all transitions
 * in one service class"):
 *   first review  (class rep, own class only):
 *     PENDING_FIRST  -approve-> PENDING_SECOND, -reject-> REJECTED, -return-> RETURNED
 *   second review (advisor, assigned classes only):
 *     PENDING_SECOND -approve-> APPROVED (+ confirmed points),
 *                    -reject-> REJECTED, -return-> RETURNED
 *   batch approve (advisor)
 *
 * Double-review guard (D7): the transition is one conditional UPDATE
 *   UPDATE application SET status = ? WHERE id = ? AND status = <from>
 * If two people race, the second UPDATE matches 0 rows and is refused.
 * Every action is appended to review_record (insert-only history).
 */
@Service
public class ReviewService {

    private static final Set<String> ACTIONS = Set.of("APPROVE", "REJECT", "RETURN");

    private final ApplicationMapper applicationMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final ReviewRecordMapper reviewRecordMapper;
    private final ApplicationAssembler assembler;

    public ReviewService(ApplicationMapper applicationMapper,
                         UserMapper userMapper,
                         ClassMapper classMapper,
                         ReviewRecordMapper reviewRecordMapper,
                         ApplicationAssembler assembler) {
        this.applicationMapper = applicationMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.reviewRecordMapper = reviewRecordMapper;
        this.assembler = assembler;
    }

    // ------------------------------------------------------------------ queues

    /** Applications of the rep's own class waiting for first review. */
    public List<ApplicationResponse> firstQueue(String username) {
        User reviewer = requireUser(username);
        requireRole(reviewer, "CLASS_REP", "Only class reps can see the first-review queue");
        List<Application> all = applicationMapper.selectList(new LambdaQueryWrapper<Application>()
                .eq(Application::getStatus, ApplicationStatus.PENDING_FIRST)
                .orderByAsc(Application::getId));
        return assembler.assemble(all.stream()
                .filter(app -> inMyClass(reviewer, app))
                .toList());
    }

    /** Applications of the advisor's assigned classes waiting for second review. */
    public List<ApplicationResponse> secondQueue(String username) {
        User reviewer = requireUser(username);
        requireRole(reviewer, "ADVISOR", "Only advisors can see the second-review queue");
        List<Application> all = applicationMapper.selectList(new LambdaQueryWrapper<Application>()
                .eq(Application::getStatus, ApplicationStatus.PENDING_SECOND)
                .orderByAsc(Application::getId));
        return assembler.assemble(all.stream()
                .filter(app -> inMyClass(reviewer, app))
                .toList());
    }

    // ----------------------------------------------------------------- actions

    public void firstReview(String username, Long applicationId, String action, String comment) {
        User reviewer = requireUser(username);
        requireRole(reviewer, "CLASS_REP", "Only class reps perform the first review");
        Application app = requireApplication(applicationId);
        User student = requireStudent(app);
        if (!AccessScope.isClassRepOfStudent(reviewer, student)) {
            throw new BusinessException(2503, "You can only review applications from your own class");
        }
        if (!ApplicationStatus.PENDING_FIRST.equals(app.getStatus())) {
            throw new BusinessException(2501, "This application is not waiting for your review");
        }
        String to = switch (requireAction(action)) {
            case "APPROVE" -> ApplicationStatus.PENDING_SECOND;
            case "REJECT" -> ApplicationStatus.REJECTED;
            case "RETURN" -> ApplicationStatus.RETURNED;
            default -> throw new IllegalStateException("unreachable");
        };
        applyTransition(app, ApplicationStatus.PENDING_FIRST, to, action, comment, reviewer, null);
    }

    public void secondReview(String username, Long applicationId, String action,
                             String comment, BigDecimal pointsApproved) {
        User reviewer = requireUser(username);
        requireRole(reviewer, "ADVISOR", "Only advisors perform the second review");
        Application app = requireApplication(applicationId);
        User student = requireStudent(app);
        if (!AccessScope.isAdvisorOfStudentClass(reviewer, student, classMapper)) {
            throw new BusinessException(2503, "You can only review applications from your assigned classes");
        }
        if (!ApplicationStatus.PENDING_SECOND.equals(app.getStatus())) {
            throw new BusinessException(2501, "This application is not waiting for your review");
        }
        requireAction(action);
        if ("APPROVE".equals(action) && pointsApproved == null) {
            // "confirm points": without an explicit value the requested points stand
            pointsApproved = app.getPointsRequested();
        }
        String to = switch (action) {
            case "APPROVE" -> ApplicationStatus.APPROVED;
            case "REJECT" -> ApplicationStatus.REJECTED;
            case "RETURN" -> ApplicationStatus.RETURNED;
            default -> throw new IllegalStateException("unreachable");
        };
        applyTransition(app, ApplicationStatus.PENDING_SECOND, to, action, comment, reviewer, pointsApproved);
    }

    /** Batch approve: validate EVERY item first, then apply the transitions. */
    public int batchApprove(String username, List<Long> ids, String comment) {
        User reviewer = requireUser(username);
        requireRole(reviewer, "ADVISOR", "Only advisors can batch-approve");
        List<Application> apps = ids.stream().map(this::requireApplication).toList();
        for (Application app : apps) {
            User student = requireStudent(app);
            if (!AccessScope.isAdvisorOfStudentClass(reviewer, student, classMapper)) {
                throw new BusinessException(2503,
                        "Application " + app.getId() + " is not from your assigned classes");
            }
            if (!ApplicationStatus.PENDING_SECOND.equals(app.getStatus())) {
                throw new BusinessException(2501,
                        "Application " + app.getId() + " is not waiting for your review");
            }
        }
        int done = 0;
        for (Application app : apps) {
            applyTransition(app, ApplicationStatus.PENDING_SECOND, ApplicationStatus.APPROVED,
                    "APPROVE", comment, reviewer, app.getPointsRequested());
            done++;
        }
        return done;
    }

    // ----------------------------------------------------------------- history

    public List<ReviewRecordResponse> history(String username, Long applicationId) {
        User user = requireUser(username);
        Application app = requireApplication(applicationId);
        requireHistoryAccess(user, app);
        List<ReviewRecord> records = reviewRecordMapper.selectList(
                new LambdaQueryWrapper<ReviewRecord>()
                        .eq(ReviewRecord::getApplicationId, applicationId)
                        .orderByAsc(ReviewRecord::getId));
        if (records.isEmpty()) {
            return List.of();
        }
        Set<Long> reviewerIds = records.stream()
                .map(ReviewRecord::getReviewerId).collect(Collectors.toSet());
        Map<Long, User> reviewers = userMapper.selectBatchIds(reviewerIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        return records.stream()
                .map(r -> {
                    User reviewer = reviewers.get(r.getReviewerId());
                    return new ReviewRecordResponse(r.getId(),
                            reviewer == null ? null : reviewer.getRealName(),
                            r.getFromStatus(), r.getToStatus(), r.getAction(),
                            r.getComment(), r.getCreatedAt());
                })
                .toList();
    }

    // ----------------------------------------------------------------- helpers

    /** D7: one conditional UPDATE; 0 rows means someone else got there first. */
    private void applyTransition(Application app, String from, String to, String action,
                                 String comment, User reviewer, BigDecimal pointsApproved) {
        LambdaUpdateWrapper<Application> wrapper = new LambdaUpdateWrapper<Application>()
                .eq(Application::getId, app.getId())
                .eq(Application::getStatus, from)
                .set(Application::getStatus, to);
        if (pointsApproved != null) {
            wrapper.set(Application::getPointsApproved, pointsApproved);
        }
        int updated = applicationMapper.update(null, wrapper);
        if (updated == 0) {
            throw new BusinessException(2505,
                    "This application was just processed by someone else - please reload the list");
        }
        ReviewRecord record = new ReviewRecord();
        record.setApplicationId(app.getId());
        record.setReviewerId(reviewer.getId());
        record.setFromStatus(from);
        record.setToStatus(to);
        record.setAction(action);
        record.setComment(comment);
        reviewRecordMapper.insert(record);
    }

    private boolean inMyClass(User reviewer, Application app) {
        User student = userMapper.selectById(app.getStudentId());
        if (student == null || student.getClassId() == null) {
            return false;
        }
        if ("CLASS_REP".equals(reviewer.getRole())) {
            return AccessScope.isClassRepOfStudent(reviewer, student);
        }
        return AccessScope.isAdvisorOfStudentClass(reviewer, student, classMapper);
    }

    private void requireHistoryAccess(User user, Application app) {
        if ("ADMIN".equals(user.getRole()) || app.getStudentId().equals(user.getId())) {
            return;
        }
        User student = requireStudent(app);
        if (AccessScope.isClassRepOfStudent(user, student)
                || AccessScope.isAdvisorOfStudentClass(user, student, classMapper)) {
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

    private void requireRole(User user, String role, String message) {
        if (!role.equals(user.getRole())) {
            throw new BusinessException(2502, message);
        }
    }

    private Application requireApplication(Long id) {
        Application app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BusinessException(2402, "Application not found");
        }
        return app;
    }

    private User requireStudent(Application app) {
        User student = userMapper.selectById(app.getStudentId());
        if (student == null) {
            throw new BusinessException(2402, "Application not found");
        }
        return student;
    }

    private String requireAction(String action) {
        if (action == null || !ACTIONS.contains(action)) {
            throw new BusinessException(2504, "Unknown action: " + action);
        }
        return action;
    }
}
