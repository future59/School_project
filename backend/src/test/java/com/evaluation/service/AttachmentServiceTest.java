package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.common.DownloadFile;
import com.evaluation.entity.Application;
import com.evaluation.entity.Attachment;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.AttachmentMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for AttachmentService: real temp dir for files, mocked mappers. */
class AttachmentServiceTest {

    @TempDir
    Path tempDir;

    private AttachmentMapper attachmentMapper;
    private ApplicationMapper applicationMapper;
    private UserMapper userMapper;
    private ClassMapper classMapper;
    private AttachmentService service;

    @BeforeEach
    void setUp() {
        attachmentMapper = mock(AttachmentMapper.class);
        applicationMapper = mock(ApplicationMapper.class);
        userMapper = mock(UserMapper.class);
        classMapper = mock(ClassMapper.class);
        service = new AttachmentService(attachmentMapper, applicationMapper,
                userMapper, classMapper, tempDir.toString());
    }

    private User user(Long id, String role) {
        User u = new User();
        u.setId(id);
        u.setUsername("u" + id);
        u.setRole(role);
        u.setClassId(1L);
        return u;
    }

    private Application app(Long id, Long studentId, String status) {
        Application a = new Application();
        a.setId(id);
        a.setStudentId(studentId);
        a.setStatus(status);
        return a;
    }

    private Attachment attachment(Long id, Long applicationId, String storedName) {
        Attachment a = new Attachment();
        a.setId(id);
        a.setApplicationId(applicationId);
        a.setOriginalName("cert.png");
        a.setStoredName(storedName);
        a.setContentType("image/png");
        a.setSize(10L);
        return a;
    }

    private MockMultipartFile png(String name) {
        return new MockMultipartFile("file", name, "image/png", new byte[]{1, 2, 3, 4});
    }

    @Test
    void upload_wrongContentType_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        MockMultipartFile txt = new MockMultipartFile("file", "note.txt", "text/plain", new byte[]{1});

        assertThrows(BusinessException.class, () -> service.upload("stu1", 1L, txt));
    }

    @Test
    void upload_notEditableStatus_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.APPROVED));

        assertThrows(BusinessException.class, () -> service.upload("stu1", 1L, png("cert.png")));
    }

    @Test
    void upload_tooManyFiles_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(attachmentMapper.selectCount(any(Wrapper.class))).thenReturn(5L);

        assertThrows(BusinessException.class, () -> service.upload("stu1", 1L, png("cert.png")));
    }

    @Test
    void upload_success_savesUnderRandomName() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(attachmentMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        service.upload("stu1", 1L, png("cert.png"));

        ArgumentCaptor<Attachment> captor = ArgumentCaptor.forClass(Attachment.class);
        verify(attachmentMapper).insert(captor.capture());
        Attachment saved = captor.getValue();
        assertEquals("cert.png", saved.getOriginalName());
        assertTrue(saved.getStoredName().matches("[a-f0-9]{32}\\.png"),
                "stored name must be a random UUID + extension, got: " + saved.getStoredName());
        assertTrue(Files.exists(tempDir.resolve(saved.getStoredName())),
                "the file must really be on disk");
    }

    @Test
    void download_byStranger_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(attachmentMapper.selectById(1L)).thenReturn(attachment(1L, 1L, "x.png"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 9L, ApplicationStatus.PENDING_FIRST));
        User student = user(9L, "STUDENT");
        when(userMapper.selectById(9L)).thenReturn(student);
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        assertThrows(BusinessException.class, () -> service.download("stu1", 1L));
    }

    @Test
    void download_byOwner_returnsContent() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(attachmentMapper.selectById(1L)).thenReturn(attachment(1L, 1L, "abc123.png"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        Files.write(tempDir.resolve("abc123.png"), new byte[]{9, 9, 9});

        DownloadFile file = service.download("stu1", 1L);

        assertArrayEquals(new byte[]{9, 9, 9}, file.content());
        assertEquals("cert.png", file.originalName());
    }

    @Test
    void download_byClassRepOfTheClass_isAllowed() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(4L, "CLASS_REP"));
        when(attachmentMapper.selectById(1L)).thenReturn(attachment(1L, 1L, "abc123.png"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT"));
        Files.write(tempDir.resolve("abc123.png"), new byte[]{5, 5});

        DownloadFile file = service.download("rep1", 1L);

        assertArrayEquals(new byte[]{5, 5}, file.content());
    }

    @Test
    void download_byAdvisorOfTheClass_isAllowed() throws Exception {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(2L, "ADVISOR"));
        when(attachmentMapper.selectById(1L)).thenReturn(attachment(1L, 1L, "abc123.png"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 6L, ApplicationStatus.PENDING_FIRST));
        when(userMapper.selectById(6L)).thenReturn(user(6L, "STUDENT"));
        when(classMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        Files.write(tempDir.resolve("abc123.png"), new byte[]{6, 6});

        DownloadFile file = service.download("advisor1", 1L);

        assertArrayEquals(new byte[]{6, 6}, file.content());
    }

    @Test
    void delete_byNonOwner_throws() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user(6L, "STUDENT"));
        when(attachmentMapper.selectById(1L)).thenReturn(attachment(1L, 1L, "x.png"));
        when(applicationMapper.selectById(1L)).thenReturn(app(1L, 9L, ApplicationStatus.PENDING_FIRST));

        assertThrows(BusinessException.class, () -> service.delete("stu1", 1L));
    }
}
