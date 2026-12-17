package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.dto.ScoreResponse;
import com.evaluation.dto.ScoreRow;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * ExportService writes REAL .xlsx files (EasyExcel) into a temp dir and the
 * tests read them back to prove the content.
 */
class ExportServiceTest {

    @TempDir
    Path tempDir;

    private ScoreService scoreService;
    private DeductionMapper deductionMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private EvaluationTermMapper termMapper;
    private ExportService service;

    @BeforeEach
    void setUp() {
        scoreService = mock(ScoreService.class);
        deductionMapper = mock(DeductionMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        service = new ExportService(scoreService, deductionMapper,
                userMapper, classMapper, termMapper);
    }

    @Test
    void classRanking_writesReadableXlsxWithAllRows() throws Exception {
        when(scoreService.classRanking("advisor1", 1L)).thenReturn(List.of(
                new ScoreRow(1, 6L, "20230102", "Li Hua",
                        new BigDecimal("88.00"), new BigDecimal("13.50"),
                        new BigDecimal("2.00"), new BigDecimal("99.50")),
                new ScoreRow(2, 7L, "20230103", "Zhao Lei",
                        new BigDecimal("90.00"), new BigDecimal("0.00"),
                        new BigDecimal("0.00"), new BigDecimal("90.00"))));
        ClassInfo classInfo = new ClassInfo();
        classInfo.setName("CS Class 1");
        when(classMapper.selectById(1L)).thenReturn(classInfo);

        byte[] content = service.classRanking("advisor1", 1L);
        Path file = tempDir.resolve("ranking.xlsx");
        Files.write(file, content);

        // header row + 2 data rows (headRowNumber(0) keeps the header)
        List<Map<Integer, String>> rows = EasyExcel.read(file.toFile())
                .headRowNumber(0).sheet().doReadSync();
        assertEquals(3, rows.size());
        assertEquals("Rank", String.valueOf(rows.get(0).get(0)));
        assertTrue(String.valueOf(rows.get(1).get(2)).contains("Li Hua"),
                "second row must contain the student name");
    }

    @Test
    void studentReport_writesSectionsAndTotal() throws Exception {
        ScoreResponse score = new ScoreResponse(
                new BigDecimal("88.00"), new BigDecimal("2.00"),
                List.of(), new BigDecimal("99.50"));
        when(scoreService.scoreForStudent("stu1", 6L)).thenReturn(score);
        User student = new User();
        student.setId(6L);
        student.setStudentNo("20230102");
        student.setRealName("Li Hua");
        student.setClassId(1L);
        when(userMapper.selectById(6L)).thenReturn(student);
        EvaluationTerm term = new EvaluationTerm();
        term.setId(2L);
        term.setAcademicYear("2026-2027");
        term.setSemester(1);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term);
        ClassInfo classInfo = new ClassInfo();
        classInfo.setName("CS Class 1");
        when(classMapper.selectById(1L)).thenReturn(classInfo);
        when(deductionMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        byte[] content = service.studentReport("stu1", 6L);
        Path file = tempDir.resolve("report.xlsx");
        Files.write(file, content);

        List<Map<Integer, String>> rows = EasyExcel.read(file.toFile()).sheet().doReadSync();
        String whole = rows.stream()
                .map(row -> row.values().stream().map(String::valueOf).toList())
                .flatMap(List::stream)
                .reduce("", (a, b) -> a + "|" + b);
        assertTrue(whole.contains("TOTAL"), "report must contain the TOTAL row");
        assertTrue(whole.contains("99.5"), "report must contain the total value");
        assertTrue(whole.contains("Li Hua"), "report must contain the student name");
    }
}
