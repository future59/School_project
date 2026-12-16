package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.User;
import com.evaluation.mapper.ClassMapper;

/**
 * The ONE place that decides who may touch which application:
 * - a CLASS_REP may review/download/see applications of students of THEIR class
 * - an ADVISOR may do the same for THEIR assigned classes (D4)
 * Used by ApplicationService, AttachmentService and ReviewService so the
 * scope rule cannot drift apart between them.
 */
public final class AccessScope {

    private AccessScope() {
    }

    public static boolean isClassRepOfStudent(User user, User student) {
        return "CLASS_REP".equals(user.getRole())
                && student.getClassId() != null
                && student.getClassId().equals(user.getClassId());
    }

    public static boolean isAdvisorOfStudentClass(User user, User student, ClassMapper classMapper) {
        if (!"ADVISOR".equals(user.getRole()) || student.getClassId() == null) {
            return false;
        }
        Long count = classMapper.selectCount(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getAdvisorId, user.getId())
                .eq(ClassInfo::getId, student.getClassId()));
        return count != null && count > 0;
    }
}
