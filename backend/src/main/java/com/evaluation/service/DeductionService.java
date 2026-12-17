package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.DeductionRequest;
import com.evaluation.dto.DeductionResponse;
import com.evaluation.dto.ImportResult;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Deduction;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.excel.DeductionRow;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Conduct-credit deductions (design decision D9): amount + reason per
 * student per term, entered by the class's advisor or an admin.
 * The score formula SUBTRACTS them; they are not a bonus category.
 */
@Service
public class DeductionService {

    private final DeductionMapper deductionMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final EvaluationTermMapper termMapper;

    public DeductionService(DeductionMapper deductionMapper, UserMapper userMapper,
                            ClassMapper classMapper, EvaluationTermMapper termMapper) {
        this.deductionMapper = deductionMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.termMapper = termMapper;
    }

    public List<DeductionResponse> listForClass(String username, Long classId) {
        User user = requireUser(username);
        requireClassAccess(user, classId);
        EvaluationTerm active = requireActiveTerm();
        List<User> students = studentsOf(classId);
        if (students.isEmpty()) {
            return List.of();
        }
        Set<Long> studentIds = students.stream().map(User::getId).collect(Collectors.toSet());
        List<Deduction> deductions = deductionMapper.selectList(new LambdaQueryWrapper<Deduction>()
                .eq(Deduction::getTermId, active.getId())
                .in(Deduction::getStudentId, studentIds)
                .orderByDesc(Deduction::getId));
        if (deductions.isEmpty()) {
            return List.of();
        }
        Map<Long, User> studentsById = students.stream()
                .collect(Collectors.toMap(User::getId, s -> s));
        Set<Long> enteredByIds = deductions.stream()
                .map(Deduction::getEnteredBy).collect(Collectors.toSet());
        Map<Long, User> enteredBy = userMapper.selectBatchIds(enteredByIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        String className = classNameOf(classId);
        return deductions.stream()
                .map(d -> {
                    User student = studentsById.get(d.getStudentId());
                    User enterer = enteredBy.get(d.getEnteredBy());
                    return new DeductionResponse(d.getId(), d.getStudentId(),
                            student == null ? null : student.getStudentNo(),
                            student == null ? null : student.getRealName(),
                            className, d.getAmount(), d.getReason(),
                            enterer == null ? null : enterer.getRealName(),
                            d.getCreatedAt());
                })
                .toList();
    }

    public void create(String username, DeductionRequest request) {
        User user = requireUser(username);
        User student = userMapper.selectById(request.getStudentId());
        if (student == null || student.getClassId() == null) {
            throw new BusinessException(2603, "Student not found");
        }
        requireClassAccess(user, student.getClassId());
        EvaluationTerm active = requireActiveTerm();
        Deduction deduction = new Deduction();
        deduction.setStudentId(student.getId());
        deduction.setTermId(active.getId());
        deduction.setAmount(request.getAmount());
        deduction.setReason(request.getReason());
        deduction.setEnteredBy(user.getId());
        deductionMapper.insert(deduction);
    }

    public void delete(String username, Long id) {
        User user = requireUser(username);
        Deduction deduction = deductionMapper.selectById(id);
        if (deduction == null) {
            throw new BusinessException(2602, "Deduction not found");
        }
        User student = userMapper.selectById(deduction.getStudentId());
        if (student == null || student.getClassId() == null) {
            throw new BusinessException(2602, "Deduction not found");
        }
        requireClassAccess(user, student.getClassId());
        deductionMapper.deleteById(id);
    }

    /** Excel import: one row = studentNo + amount + reason; bad rows are collected. */
    public ImportResult importDeductions(String username, Long classId, MultipartFile file) {
        User user = requireUser(username);
        requireClassAccess(user, classId);
        EvaluationTerm active = requireActiveTerm();
        List<DeductionRow> rows = readRows(file);
        Map<String, User> studentsByNo = studentsOf(classId).stream()
                .filter(s -> s.getStudentNo() != null)
                .collect(Collectors.toMap(User::getStudentNo, s -> s, (a, b) -> a));

        int imported = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            DeductionRow row = rows.get(i);
            int rowNumber = i + 2;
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
            BigDecimal amount = row.getAmount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add("Row " + rowNumber + ": amount must be greater than zero");
                continue;
            }
            String reason = row.getReason() == null ? "" : row.getReason().trim();
            if (reason.isEmpty()) {
                errors.add("Row " + rowNumber + ": reason is required");
                continue;
            }
            Deduction deduction = new Deduction();
            deduction.setStudentId(student.getId());
            deduction.setTermId(active.getId());
            deduction.setAmount(amount);
            deduction.setReason(reason);
            deduction.setEnteredBy(user.getId());
            deductionMapper.insert(deduction);
            imported++;
        }
        return new ImportResult(imported, errors);
    }

    private List<DeductionRow> readRows(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return EasyExcel.read(in).head(DeductionRow.class).sheet().doReadSync();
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
