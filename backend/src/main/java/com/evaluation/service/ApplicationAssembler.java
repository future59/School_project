package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.ApplicationResponse;
import com.evaluation.dto.AttachmentResponse;
import com.evaluation.entity.Application;
import com.evaluation.entity.Attachment;
import com.evaluation.entity.Category;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.mapper.AttachmentMapper;
import com.evaluation.mapper.CategoryMapper;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Turns application rows into UI responses (category name, student info,
 * class name, attachments) with small in-memory joins. Shared by
 * ApplicationService (student side) and ReviewService (reviewer queues).
 */
@Service
public class ApplicationAssembler {

    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ClassMapper classMapper;
    private final AttachmentMapper attachmentMapper;

    public ApplicationAssembler(CategoryMapper categoryMapper,
                                UserMapper userMapper,
                                ClassMapper classMapper,
                                AttachmentMapper attachmentMapper) {
        this.categoryMapper = categoryMapper;
        this.userMapper = userMapper;
        this.classMapper = classMapper;
        this.attachmentMapper = attachmentMapper;
    }

    public List<ApplicationResponse> assemble(List<Application> apps) {
        if (apps.isEmpty()) {
            return List.of();
        }
        Set<Long> categoryIds = apps.stream().map(Application::getCategoryId).collect(Collectors.toSet());
        Map<Long, Category> categories = categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
        Set<Long> studentIds = apps.stream().map(Application::getStudentId).collect(Collectors.toSet());
        Map<Long, User> students = userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, s -> s));
        Set<Long> classIds = students.values().stream()
                .map(User::getClassId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> classNames = classIds.isEmpty() ? Map.of()
                : classMapper.selectBatchIds(classIds).stream()
                        .collect(Collectors.toMap(ClassInfo::getId, ClassInfo::getName));
        Set<Long> appIds = apps.stream().map(Application::getId).collect(Collectors.toSet());
        Map<Long, List<AttachmentResponse>> attachmentsByApp =
                attachmentMapper.selectList(new LambdaQueryWrapper<Attachment>()
                                .in(Attachment::getApplicationId, appIds)
                                .orderByAsc(Attachment::getId))
                        .stream()
                        .collect(Collectors.groupingBy(Attachment::getApplicationId,
                                Collectors.mapping(a -> new AttachmentResponse(a.getId(),
                                        a.getOriginalName(), a.getContentType(),
                                        a.getSize(), a.getUploadedAt()),
                                        Collectors.toList())));

        return apps.stream().map(app -> {
            User student = students.get(app.getStudentId());
            Category category = categories.get(app.getCategoryId());
            String className = student != null && student.getClassId() != null
                    ? classNames.get(student.getClassId()) : null;
            return new ApplicationResponse(
                    app.getId(), app.getStudentId(),
                    student == null ? null : student.getRealName(),
                    student == null ? null : student.getStudentNo(),
                    className,
                    app.getTermId(), app.getCategoryId(),
                    category == null ? null : category.getName(),
                    app.getTitle(), app.getDescription(),
                    app.getPointsRequested(), app.getPointsApproved(),
                    app.getStatus(), app.getCreatedAt(), app.getUpdatedAt(),
                    attachmentsByApp.getOrDefault(app.getId(), List.of()));
        }).toList();
    }
}
