package com.evaluation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.dto.ReviewRecordResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.ReviewRecord;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.AttachmentMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.ReviewRecordMapper;
import com.evaluation.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the review state machine and the D7 double-review guard.
 * All mappers mocked - the transition SQL is inspected via the captured
 * LambdaUpdateWrapper.
 */
class ReviewServiceTest {

    private ApplicationMapper applicationMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private ReviewRecordMapper reviewRecordMapper;
    private ReviewService service;

    @BeforeAll
    static void initMybatisPlus() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), Application.class);
    }

    @BeforeEach
    void setUp() {
        applicationMapper = mock(ApplicationMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        reviewRecordMapper = mock(ReviewRecordMapper.class);
        CategoryMapper categoryMapper = mock(CategoryMapper.class);
        AttachmentMapper attachmentMapper = mock(AttachmentMapper.class);
        ApplicationAssembler assembler =
                new ApplicationAssembler(categoryMapper, userMapper, classMapper, attachmentMapper);
        service = new ReviewService(applicationMapper, userMapper, classMapper,
                reviewRecordMapper, assembler);
    }

    private User user(Long id, String role, Long classId) {
        User u = new User();
        u.setId(id);
        u.setUsername("u" + id);
        u.setRealName("Name" + id);
        u.setRole(role);
        u.setClassId(classId);
        return u;
    }

    private Application app(Long id, Long studentId, String status, String points) {
        Application a = new Application();
        a.setId(id);
        a.setStudentId(studentId);
        a.setStatus(status);
        a.setPointsRequested(new BigDecimal(points));
        return a;
    }

    private ReviewRecord record(Long id, Long reviewerId, String from, String to, String action) {
        ReviewRecord r = new ReviewRecord();
        r.setId(id);
        r.setApplicationId(1L);
        r.setReviewerId(reviewerId);
        r.setFromStatus(from);
        r.setToStatus(to);
        r.setAction(action);
        return r;
    }

    // -------------------------------------------------------------- first review

    @Test
    void firstReview_approve_movesToPendingSecond_andRecords() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP", 1L));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST, "3.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(applicationMapper.update(any(), any(Wrapper.class))).thenReturn(1);

        service.firstReview("rep1", 1L, "APPROVE", "looks good");

        ArgumentCaptor<ReviewRecord> captor = ArgumentCaptor.forClass(ReviewRecord.class);
        verify(reviewRecordMapper).insert(captor.capture());
        assertEquals(ApplicationStatus.PENDING_FIRST, captor.getValue().getFromStatus());
        assertEquals(ApplicationStatus.PENDING_SECOND, captor.getValue().getToStatus());
        assertEquals("APPROVE", captor.getValue().getAction());
        assertEquals(4L, captor.getValue().getReviewerId());
        assertEquals("looks good", captor.getValue().getComment());
    }

    @Test
    void firstReview_byNonRep_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT", 1L));

        assertThrows(BusinessException.class, () -> service.firstReview("stu1", 1L, "APPROVE", null));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    @Test
    void firstReview_otherClass_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP", 1L));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 8L, ApplicationStatus.PENDING_FIRST, "3.00"));
        when(userMapper.selectById(8L)).thenReturn(user(8L, "STUDENT", 3L));

        assertThrows(BusinessException.class, () -> service.firstReview("rep1", 1L, "APPROVE", null));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    @Test
    void firstReview_wrongStatus_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP", 1L));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.APPROVED, "3.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));

        assertThrows(BusinessException.class, () -> service.firstReview("rep1", 1L, "APPROVE", null));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    @Test
    void firstReview_race_secondReviewerIsRefused() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP", 1L));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST, "3.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        // D7: the conditional UPDATE matched 0 rows - someone else got there first
        when(applicationMapper.update(any(), any(Wrapper.class))).thenReturn(0);

        assertThrows(BusinessException.class, () -> service.firstReview("rep1", 1L, "APPROVE", null));
        verify(reviewRecordMapper, never()).insert(any(ReviewRecord.class));
    }

    // ------------------------------------------------------------- second review

    @Test
    void secondReview_approve_withoutExplicitPoints_confirmsRequested() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_SECOND, "4.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(applicationMapper.update(any(), any(Wrapper.class))).thenReturn(1);

        service.secondReview("advisor1", 1L, "APPROVE", null, null);

        ArgumentCaptor<AbstractWrapper> captor = ArgumentCaptor.forClass(AbstractWrapper.class);
        verify(applicationMapper).update(any(), captor.capture());
        assertTrue(captor.getValue().getParamNameValuePairs()
                        .containsValue(new BigDecimal("4.00")),
                "without explicit points the requested points must be confirmed");
    }

    @Test
    void secondReview_approve_withExplicitPoints_usesThem() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_SECOND, "4.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(applicationMapper.update(any(), any(Wrapper.class))).thenReturn(1);

        service.secondReview("advisor1", 1L, "APPROVE", "awarded less", new BigDecimal("2.50"));

        ArgumentCaptor<AbstractWrapper> captor = ArgumentCaptor.forClass(AbstractWrapper.class);
        verify(applicationMapper).update(any(), captor.capture());
        assertTrue(captor.getValue().getParamNameValuePairs()
                .containsValue(new BigDecimal("2.50")));
    }

    @Test
    void secondReview_advisorOfOtherClass_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(3L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_SECOND, "4.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        assertThrows(BusinessException.class,
                () -> service.secondReview("advisor2", 1L, "APPROVE", null, null));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    @Test
    void secondReview_wrongStatus_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST, "4.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.secondReview("advisor1", 1L, "APPROVE", null, null));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    // --------------------------------------------------------------------- batch

    @Test
    void batchApprove_oneInvalidItem_blocksTheWholeBatch() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_SECOND, "4.00"));
        when(applicationMapper.selectById(2L))
                .thenReturn(app(2L, 7L, ApplicationStatus.REJECTED, "4.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(userMapper.selectById(7L)).thenReturn(user(7L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        assertThrows(BusinessException.class,
                () -> service.batchApprove("advisor1", List.of(1L, 2L), "batch"));
        verify(applicationMapper, never()).update(any(), any(Wrapper.class));
    }

    @Test
    void batchApprove_allValid_approvesEveryOne() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR", null));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.PENDING_SECOND, "4.00"));
        when(applicationMapper.selectById(2L))
                .thenReturn(app(2L, 7L, ApplicationStatus.PENDING_SECOND, "5.00"));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT", 1L));
        when(userMapper.selectById(7L)).thenReturn(user(7L, "STUDENT", 1L));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        when(applicationMapper.update(any(), any(Wrapper.class))).thenReturn(1);

        int done = service.batchApprove("advisor1", List.of(1L, 2L), "batch");

        assertEquals(2, done);
        verify(reviewRecordMapper, times(2)).insert(any(ReviewRecord.class));
    }

    // ------------------------------------------------------------------- history

    @Test
    void history_byOwner_returnsRecordsWithReviewerNames() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT", 1L));
        when(applicationMapper.selectById(1L))
                .thenReturn(app(1L, 6L, ApplicationStatus.APPROVED, "3.00"));
        when(reviewRecordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                record(1L, 4L, ApplicationStatus.PENDING_FIRST, ApplicationStatus.PENDING_SECOND, "APPROVE"),
                record(2L, 2L, ApplicationStatus.PENDING_SECOND, ApplicationStatus.APPROVED, "APPROVE")));
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(
                user(4L, "CLASS_REP", 1L), user(2L, "ADVISOR", null)));

        List<ReviewRecordResponse> history = service.history("stu1", 1L);

        assertEquals(2, history.size());
        assertEquals("Name4", history.get(0).getReviewerName());
        assertEquals("Name2", history.get(1).getReviewerName());
    }
}
