package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.dto.DeductionRequest;
import com.evaluation.dto.ImportResult;
import com.evaluation.entity.Deduction;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.excel.DeductionRow;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.DeductionMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for DeductionService, incl. a real .xlsx import round-trip. */
class DeductionServiceTest {

    @TempDir
    Path tempDir;

    private DeductionMapper deductionMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private EvaluationTermMapper termMapper;
    private DeductionService service;

    @BeforeEach
    void setUp() {
        deductionMapper = mock(DeductionMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        service = new DeductionService(deductionMapper, userMapper, classMapper, termMapper);
    }

    private User advisor() {
        User u = new User();
        u.setId(2L);
        u.setUsername("advisor1");
        u.setRole("ADVISOR");
        return u;
    }

    private User student(Long id, String studentNo) {
        User u = new User();
        u.setId(id);
        u.setUsername("u" + id);
        u.setRealName("Name" + id);
        u.setRole("STUDENT");
        u.setStudentNo(studentNo);
        u.setClassId(1L);
        return u;
    }

    private EvaluationTerm term() {
        EvaluationTerm t = new EvaluationTerm();
        t.setId(2L);
        return t;
    }

    private DeductionRequest request(Long studentId, String amount, String reason) {
        DeductionRequest r = new DeductionRequest();
        r.setStudentId(studentId);
        r.setAmount(new BigDecimal(amount));
        r.setReason(reason);
        return r;
    }

    private MockMultipartFile xlsxOf(List<DeductionRow> rows) throws Exception {
        Path xlsx = tempDir.resolve("deductions.xlsx");
        EasyExcel.write(xlsx.toFile()).head(DeductionRow.class).sheet().doWrite(rows);
        return new MockMultipartFile("file", "deductions.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                Files.readAllBytes(xlsx));
    }

    private DeductionRow row(String studentNo, String amount, String reason) {
        DeductionRow r = new DeductionRow();
        r.setStudentNo(studentNo);
        r.setAmount(amount == null ? null : new BigDecimal(amount));
        r.setReason(reason);
        return r;
    }

    @Test
    void create_inScope_inserts() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(userMapper.selectById(6L)).thenReturn(student(6L, "20230102"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());

        service.create("advisor1", request(6L, "1.50", "Late to class"));

        ArgumentCaptor<Deduction> captor = ArgumentCaptor.forClass(Deduction.class);
        verify(deductionMapper).insert(captor.capture());
        assertEquals(6L, captor.getValue().getStudentId());
        assertEquals(2L, captor.getValue().getTermId());
        assertEquals(0, new BigDecimal("1.50").compareTo(captor.getValue().getAmount()));
        assertEquals("Late to class", captor.getValue().getReason());
        assertEquals(2L, captor.getValue().getEnteredBy());
    }

    @Test
    void create_studentOfOtherClass_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(userMapper.selectById(8L)).thenReturn(student(8L, "20230106"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        assertThrows(BusinessException.class,
                () -> service.create("advisor1", request(8L, "1.50", "Late")));
    }

    @Test
    void delete_notFound_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(deductionMapper.selectById(99L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.delete("advisor1", 99L));
    }

    @Test
    void import_mixedRows_importsValidAndCollectsErrors() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(userMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                student(6L, "20230102"), student(7L, "20230103")));

        MockMultipartFile file = xlsxOf(List.of(
                row("20230102", "1.50", "Late to class"),  // valid
                row("20230103", "0", "zero amount"),       // amount must be > 0
                row("999999", "1.00", "unknown")));        // unknown student

        ImportResult result = service.importDeductions("advisor1", 1L, file);

        assertEquals(1, result.getImported());
        assertEquals(2, result.getErrors().size());
        verify(deductionMapper, times(1)).insert(any(Deduction.class));
    }
}
