package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.common.ApplicationStatus;
import com.evaluation.common.DownloadFile;
import com.evaluation.entity.Application;
import com.evaluation.entity.Attachment;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ApplicationMapper;
import com.evaluation.mapper.AttachmentMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

/**
 * Attachment upload / download / delete (design decision D8):
 * - only PDF, JPG, PNG; at most 5 MB per file; at most 5 per application
 * - stored on disk under a random name (UUID + extension); the original
 *   name lives only in the database
 * - files can only change while the application is PENDING_FIRST or RETURNED
 * - download checks permission: owner, class rep of the student's class,
 *   advisor of that class, or admin - nobody else
 */
@Service
public class AttachmentService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final int MAX_FILES_PER_APPLICATION = 5;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("application/pdf", "image/jpeg", "image/png");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png");

    private final AttachmentMapper attachmentMapper;
    private final ApplicationMapper applicationMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final String uploadDir;

    public AttachmentService(AttachmentMapper attachmentMapper,
                             ApplicationMapper applicationMapper,
                             UserMapper userMapper,
                             ClassMapper classMapper,
                             @Value("${app.upload-dir}") String uploadDir) {
        this.attachmentMapper = attachmentMapper;
        this.applicationMapper = applicationMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.uploadDir = uploadDir;
    }

    public void upload(String username, Long applicationId, MultipartFile file) {
        User user = requireUser(username);
        Application app = requireOwnApplication(applicationId, user);
        requireEditable(app);

        if (file == null || file.isEmpty()) {
            throw new BusinessException(2406, "No file received");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(2406, "File is too large (max 5 MB)");
        }
        String originalName = file.getOriginalFilename();
        String extension = extensionOf(originalName);
        if (!ALLOWED_CONTENT_TYPES.contains(file.getContentType())
                || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(2407, "Only PDF, JPG and PNG files are allowed");
        }
        Long existing = attachmentMapper.selectCount(new LambdaQueryWrapper<Attachment>()
                .eq(Attachment::getApplicationId, applicationId));
        if (existing >= MAX_FILES_PER_APPLICATION) {
            throw new BusinessException(2408, "At most 5 attachments per application");
        }

        // Random name on disk - the client's filename is never used (D8).
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath();
            Files.createDirectories(dir);
            Files.copy(file.getInputStream(), dir.resolve(storedName));
        } catch (IOException e) {
            throw new BusinessException(2409, "Could not save the file on the server");
        }

        Attachment attachment = new Attachment();
        attachment.setApplicationId(applicationId);
        attachment.setOriginalName(originalName);
        attachment.setStoredName(storedName);
        attachment.setContentType(file.getContentType());
        attachment.setSize(file.getSize());
        attachmentMapper.insert(attachment);
    }

    public DownloadFile download(String username, Long id) {
        User user = requireUser(username);
        Attachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw new BusinessException(2402, "Attachment not found");
        }
        Application app = applicationMapper.selectById(attachment.getApplicationId());
        if (app == null) {
            throw new BusinessException(2402, "Attachment not found");
        }
        requireDownloadPermission(user, app);
        try {
            Path path = Paths.get(uploadDir).toAbsolutePath().resolve(attachment.getStoredName());
            byte[] content = Files.readAllBytes(path);
            return new DownloadFile(content, attachment.getOriginalName(), attachment.getContentType());
        } catch (IOException e) {
            throw new BusinessException(2409, "File is missing on the server");
        }
    }

    public void delete(String username, Long id) {
        User user = requireUser(username);
        Attachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            throw new BusinessException(2402, "Attachment not found");
        }
        Application app = applicationMapper.selectById(attachment.getApplicationId());
        if (app == null || !app.getStudentId().equals(user.getId())) {
            throw new BusinessException(2402, "Attachment not found");
        }
        requireEditable(app);
        attachmentMapper.deleteById(id);
        try {
            Files.deleteIfExists(Paths.get(uploadDir).toAbsolutePath().resolve(attachment.getStoredName()));
        } catch (IOException ignored) {
            // the row is gone; a stray file on disk is harmless
        }
    }

    private Application requireOwnApplication(Long applicationId, User user) {
        Application app = applicationMapper.selectById(applicationId);
        if (app == null || !app.getStudentId().equals(user.getId())) {
            throw new BusinessException(2402, "Application not found");
        }
        return app;
    }

    private void requireEditable(Application app) {
        if (!ApplicationStatus.PENDING_FIRST.equals(app.getStatus())
                && !ApplicationStatus.RETURNED.equals(app.getStatus())) {
            throw new BusinessException(2405,
                    "Attachments can only change while the application is pending first review or returned");
        }
    }

    /** The engineering rule "check permission before download", applied. */
    private void requireDownloadPermission(User user, Application app) {
        if ("ADMIN".equals(user.getRole()) || app.getStudentId().equals(user.getId())) {
            return;
        }
        User student = userMapper.selectById(app.getStudentId());
        if (student == null || student.getClassId() == null) {
            throw new BusinessException(2402, "Attachment not found");
        }
        if ("CLASS_REP".equals(user.getRole()) && student.getClassId().equals(user.getClassId())) {
            return;
        }
        if ("ADVISOR".equals(user.getRole())) {
            Long count = classMapper.selectCount(new LambdaQueryWrapper<ClassInfo>()
                    .eq(ClassInfo::getAdvisorId, user.getId())
                    .eq(ClassInfo::getId, student.getClassId()));
            if (count > 0) {
                return;
            }
        }
        throw new BusinessException(2402, "Attachment not found");
    }

    private User requireUser(String username) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        return user;
    }

    private String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
    }
}
