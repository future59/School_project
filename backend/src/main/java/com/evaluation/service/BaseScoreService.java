package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.dto.BaseScoreResponse;
import com.evaluation.dto.BaseScoreUpsertRequest;
import com.evaluation.dto.ImportResult;
import com.evaluation.entity.BaseScore;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.excel.BaseScoreRow;
import com.evaluation.mapper.BaseScoreMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Base scores (0-100, design decision D1), one row per student per active
 * term (unique key student_id + term_id). Entered by the class's advisor
 * (their classes only) or an admin; single entry and Excel import.
 */
@Service
public class BaseScoreService {

    private final BaseScoreMapper baseScoreMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final EvaluationTermMapper termMapper;

    public BaseScoreService(BaseScoreMapper baseScoreMapper, UserMapper userMapper,
                            ClassMapper classMapper, EvaluationTermMapper termMapper) {
        this.baseScoreMapper = baseScoreMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.termMapper = termMapper;
    }

    public List<BaseScoreResponse> listForClass(String username, Long classId) {
        User user = requireUser(username);
        requireClassAccess(user, classId);
        EvaluationTerm active = requireActiveTerm();
        List<User> students = studentsOf(classId);
        if (students.isEmpty()) {
            return List.of();
        }
        Set<Long> studentIds = students.stream().map(User::getId).collect(Collectors.toSet());
        Map<Long, BaseScore> scores = baseScoreMapper.selectList(new LambdaQueryWrapper<BaseScore>()
                        .eq(BaseScore::getTermId, active.getId())
                        .in(BaseScore::getStudentId, studentIds))
                .stream().collect(Collectors.toMap(BaseScore::getStudentId, b -> b));
        Set<Long> enteredByIds = scores.values().stream()
                .map(BaseScore::getEnteredBy).collect(Collectors.toSet());
        Map<Long, User> enteredBy = enteredByIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(enteredByIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u));
        String className = classNameOf(classId);
        return students.stream()
                .map(s -> {
                    BaseScore b = scores.get(s.getId());
                    User enterer = b == null ? null : enteredBy.get(b.getEnteredBy());
                    return new BaseScoreResponse(s.getId(), s.getStudentNo(), s.getRealName(),
                            className, b == null ? null : b.getScore(),
                            enterer == null ? null : enterer.getRealName(),
                            b == null ? null : b.getCreatedAt());
                })
                .toList();
    }

    /** Upsert: a student has AT MOST one base score per term (DB unique key). */
    public void upsert(String username, Long studentId, BaseScoreUpsertRequest request) {
        User user = requireUser(username);
        User student = requireStudentInScope(user, studentId);
        EvaluationTerm active = requireActiveTerm();
        apply(student.getId(), active.getId(), request.getScore(), user.getId());
    }

    /** Excel import: one row = studentNo + score; bad rows are collected, not thrown. */
    public ImportResult importScores(String username, Long classId, MultipartFile file) {
        User user = requireUser(username);
        requireClassAccess(user, classId);
        EvaluationTerm active = requireActiveTerm();
        List<BaseScoreRow> rows = readRows(file);
        Map<String, User> studentsByNo = studentsOf(classId).stream()
                .filter(s -> s.getStudentNo() != null)
                .collect(Collectors.toMap(User::getStudentNo, s -> s, (a, b) -> a));

        int imported = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            BaseScoreRow row = rows.get(i);
            int rowNumber = i + 2; // header is row 1
            if (row == null) {
                continue;
            }
            String studentNo = row.getStudentNo() == null ? "" : row.getStudentNo().trim();
            if (studentNo.isEmpty()) {
                errors.add("Row " + rowNumber + ": student number is empty");
                continue;
            }
            User student = studentsByNo.get(studentNo);
            if (student == null) {
                errors.add("Row " + rowNumber + ": student " + studentNo + " is not in this class");
                continue;
            }
            BigDecimal score = row.getScore();
            if (score == null || score.compareTo(BigDecimal.ZERO) < 0
                    || score.compareTo(new BigDecimal("100")) > 0) {
                errors.add("Row " + rowNumber + ": score must be between 0 and 100");
                continue;
            }
            apply(student.getId(), active.getId(), score, user.getId());
            imported++;
        }
        return new ImportResult(imported, errors);
    }

    private void apply(Long studentId, Long termId, BigDecimal score, Long enteredBy) {
        BaseScore existing = baseScoreMapper.selectOne(new LambdaQueryWrapper<BaseScore>()
                .eq(BaseScore::getStudentId, studentId)
                .eq(BaseScore::getTermId, termId));
        if (existing == null) {
            BaseScore baseScore = new BaseScore();
            baseScore.setStudentId(studentId);
            baseScore.setTermId(termId);
            baseScore.setScore(score);
            baseScore.setEnteredBy(enteredBy);
            baseScoreMapper.insert(baseScore);
        } else {
            // created_at doubles as "last changed at" (the table has no ON UPDATE)
            LambdaUpdateWrapper<BaseScore> wrapper = new LambdaUpdateWrapper<BaseScore>()
                    .eq(BaseScore::getId, existing.getId())
                    .set(BaseScore::getScore, score)
                    .set(BaseScore::getEnteredBy, enteredBy)
                    .set(BaseScore::getCreatedAt, LocalDateTime.now());
            baseScoreMapper.update(null, wrapper);
        }
    }

    private List<BaseScoreRow> readRows(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return EasyExcel.read(in).head(BaseScoreRow.class).sheet().doReadSync();
        } catch (IOException e) {
            throw new BusinessException(2409, "Could not read the uploaded file");
        } catch (ExcelAnalysisException e) {
            throw new BusinessException(2610, "The file is not a valid Excel (.xlsx) file");
        }
    }

    private List<User> studentsOf(Long classId) {
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getClassId, classId)
                .and(w -> w.eq(User::getRole, "STUDENT").or().eq(User::getRole, "CLASS_REP"))
                .orderByAsc(User::getStudentNo));
    }

    private User requireStudentInScope(User user, Long studentId) {
        User student = userMapper.selectById(studentId);
        if (student == null || student.getClassId() == null) {
            throw new BusinessException(2603, "Student not found");
        }
        requireClassAccess(user, student.getClassId());
        return student;
    }

    private void requireClassAccess(User user, Long classId) {
        if ("ADMIN".equals(user.getRole())) {
            return;
        }
        if (!AccessScope.isAdvisorOfClass(user, classId, classMapper)) {
            throw new BusinessException(2603, "You can only manage your assigned classes");
        }
    }

    private String classNameOf(Long classId) {
        ClassInfo classInfo = classMapper.selectById(classId);
        return classInfo == null ? null : classInfo.getName();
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
}
