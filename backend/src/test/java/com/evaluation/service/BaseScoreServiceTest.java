package com.evaluation.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.dto.BaseScoreUpsertRequest;
import com.evaluation.dto.ImportResult;
import com.evaluation.entity.BaseScore;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.excel.BaseScoreRow;
import com.evaluation.mapper.BaseScoreMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.EvaluationTermMapper;
import com.evaluation.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for BaseScoreService. The Excel import is tested with a REAL
 * .xlsx file (written and read back through EasyExcel) in a temp dir.
 */
class BaseScoreServiceTest {

    @TempDir
    Path tempDir;

    private BaseScoreMapper baseScoreMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private EvaluationTermMapper termMapper;
    private BaseScoreService service;

    @BeforeAll
    static void initMybatisPlus() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), BaseScore.class);
    }

    @BeforeEach
    void setUp() {
        baseScoreMapper = mock(BaseScoreMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        termMapper = mock(EvaluationTermMapper.class);
        service = new BaseScoreService(baseScoreMapper, userMapper, classMapper, termMapper);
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

    private BaseScoreUpsertRequest request(String score) {
        BaseScoreUpsertRequest r = new BaseScoreUpsertRequest();
        r.setScore(new BigDecimal(score));
        return r;
    }

    private MockMultipartFile xlsxOf(List<BaseScoreRow> rows) throws Exception {
        Path xlsx = tempDir.resolve("import.xlsx");
        EasyExcel.write(xlsx.toFile()).head(BaseScoreRow.class).sheet().doWrite(rows);
        return new MockMultipartFile("file", "import.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                Files.readAllBytes(xlsx));
    }

    private BaseScoreRow row(String studentNo, String score) {
        BaseScoreRow r = new BaseScoreRow();
        r.setStudentNo(studentNo);
        r.setScore(score == null ? null : new BigDecimal(score));
        return r;
    }

    @Test
    void upsert_whenNoRowExists_inserts() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(userMapper.selectById(6L)).thenReturn(student(6L, "20230102"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(baseScoreMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        service.upsert("advisor1", 6L, request("85.50"));

        ArgumentCaptor<BaseScore> captor = ArgumentCaptor.forClass(BaseScore.class);
        verify(baseScoreMapper).insert(captor.capture());
        assertEquals(6L, captor.getValue().getStudentId());
        assertEquals(2L, captor.getValue().getTermId());
        assertEquals(0, new BigDecimal("85.50").compareTo(captor.getValue().getScore()));
        assertEquals(2L, captor.getValue().getEnteredBy());
    }

    @Test
    void upsert_whenRowExists_updates() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(userMapper.selectById(6L)).thenReturn(student(6L, "20230102"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(baseScoreMapper.selectOne(any(Wrapper.class))).thenReturn(new BaseScore());

        service.upsert("advisor1", 6L, request("90.00"));

        verify(baseScoreMapper).update(isNull(), any(Wrapper.class));
    }

    @Test
    void upsert_studentOfOtherClass_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(userMapper.selectById(8L)).thenReturn(student(8L, "20230106"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        assertThrows(BusinessException.class,
                () -> service.upsert("advisor1", 8L, request("85.50")));
    }

    @Test
    void import_mixedRows_importsValidAndCollectsErrors() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(advisor());
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(termMapper.selectOne(any(Wrapper.class))).thenReturn(term());
        when(userMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                student(6L, "20230102"), student(7L, "20230103")));
        when(baseScoreMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        MockMultipartFile file = xlsxOf(List.of(
                row("20230102", "88.00"),   // valid
                row("999999", "88.00"),     // unknown student
                row("20230103", "120.00"))); // out of range

        ImportResult result = service.importScores("advisor1", 1L, file);

        assertEquals(1, result.getImported());
        assertEquals(2, result.getErrors().size());
        verify(baseScoreMapper, times(1)).insert(any(BaseScore.class));
    }
}
