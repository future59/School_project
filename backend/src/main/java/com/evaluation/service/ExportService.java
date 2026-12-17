package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.CategoryContribution;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Deduction;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel EXPORT (Stage 9), streaming .xlsx through EasyExcel:
 * - class ranking sheet: the D3-ranked rows (scope checked by ScoreService)
 * - individual student report: info, category breakdown, deduction details,
 *   and the total (scope checked by ScoreService.scoreForStudent)
 *
 * The methods return BYTES instead of writing to the HTTP response directly:
 * this way a BusinessException (e.g. scope denied) is thrown BEFORE any
 * response header is set, and the global handler can still answer with the
 * normal {code, message} envelope.
 */
@Service
public class ExportService {

    private final ScoreService scoreService;
    private final DeductionMapper deductionMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final EvaluationTermMapper termMapper;

    public ExportService(ScoreService scoreService, DeductionMapper deductionMapper,
                         UserMapper userMapper, ClassMapper classMapper,
                         EvaluationTermMapper termMapper) {
        this.scoreService = scoreService;
        this.deductionMapper = deductionMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.termMapper = termMapper;
    }

    public byte[] classRanking(String username, Long classId) {
        // ScoreService re-checks the scope (advisor of the class / rep / admin).
        List<ScoreRow> ranking = scoreService.classRanking(username, classId);
        ClassInfo classInfo = classMapper.selectById(classId);
        String sheetName = classInfo == null ? "Class ranking" : classInfo.getName();
        if (sheetName.length() > 31) {
            sheetName = sheetName.substring(0, 31); // Excel sheet names are limited
        }
        List<List<String>> head = List.of(
                List.of("Rank"), List.of("Student No"), List.of("Name"),
                List.of("Base"), List.of("Bonus"), List.of("Deductions"), List.of("Total"));
        List<List<Object>> rows = ranking.stream()
                .map(r -> List.<Object>of(r.getRank(), r.getStudentNo(), r.getStudentName(),
                        r.getBaseScore(), r.getBonusPoints(), r.getDeductions(), r.getTotal()))
                .toList();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out).head(head).sheet(sheetName).doWrite(rows);
        return out.toByteArray();
    }

    public byte[] studentReport(String username, Long studentId) {
        // ScoreService re-checks the scope (self / advisor of the class / admin).
        ScoreResponse score = scoreService.scoreForStudent(username, studentId);
        User student = userMapper.selectById(studentId);
        EvaluationTerm active = termMapper.selectOne(new LambdaQueryWrapper<EvaluationTerm>()
                .eq(EvaluationTerm::getIsActive, 1));
        String className = student.getClassId() == null ? null
                : classMapper.selectById(student.getClassId()) == null ? null
                : classMapper.selectById(student.getClassId()).getName();
        String termLabel = active == null ? "-"
                : active.getAcademicYear() + " semester " + active.getSemester();

        List<List<Object>> rows = new ArrayList<>();
        rows.add(List.<Object>of("Student Comprehensive Evaluation Report"));
        rows.add(List.of());
        rows.add(List.<Object>of("Student No", student.getStudentNo()));
        rows.add(List.<Object>of("Name", student.getRealName()));
        rows.add(List.<Object>of("Class", className));
        rows.add(List.<Object>of("Term", termLabel));
        rows.add(List.of());

        rows.add(List.<Object>of("Category", "Approved points", "Cap", "Weight", "Contribution"));
        for (CategoryContribution c : score.getContributions()) {
            rows.add(List.<Object>of(c.getCategoryName(), c.getApprovedPoints(),
                    c.getCap(), c.getWeight(), c.getContribution()));
        }
        rows.add(List.of());

        rows.add(List.<Object>of("Deductions"));
        List<Deduction> deductions = deductionMapper.selectList(new LambdaQueryWrapper<Deduction>()
                .eq(Deduction::getStudentId, studentId)
                .eq(Deduction::getTermId, active == null ? null : active.getId())
                .orderByAsc(Deduction::getId));
        if (deductions.isEmpty()) {
            rows.add(List.<Object>of("none"));
        } else {
            for (Deduction d : deductions) {
                rows.add(List.<Object>of(d.getAmount(), d.getReason()));
            }
        }
        rows.add(List.of());

        BigDecimal bonus = score.getContributions().stream()
                .map(CategoryContribution::getContribution)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        rows.add(List.<Object>of("Base score", score.getBaseScore()));
        rows.add(List.<Object>of("Bonus points", bonus));
        rows.add(List.<Object>of("Deductions total", score.getDeductions()));
        rows.add(List.<Object>of("TOTAL", score.getTotal()));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out).sheet("Student report").doWrite(rows);
        return out.toByteArray();
    }
}
