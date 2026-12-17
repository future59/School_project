package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.evaluation.dto.ClassRequest;
import com.evaluation.dto.ClassResponse;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Major;
import com.evaluation.entity.User;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.MajorMapper;
import com.evaluation.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Class CRUD plus the advisor / class-rep assignment (design decisions D4, D5).
 * Business rules:
 * - the advisor must be a user with role ADVISOR, the rep with role CLASS_REP
 * - class names are unique within one major
 * - a class with students cannot be deleted
 */
@Service
public class ClassService {

    private final ClassMapper classMapper;
    private final MajorMapper majorMapper;
    private final UserMapper userMapper;

    public ClassService(ClassMapper classMapper, MajorMapper majorMapper, UserMapper userMapper) {
        this.classMapper = classMapper;
        this.majorMapper = majorMapper;
        this.userMapper = userMapper;
    }

    public List<ClassResponse> list() {
        List<ClassInfo> classes = classMapper.selectList(new LambdaQueryWrapper<ClassInfo>()
                .orderByAsc(ClassInfo::getId));
        if (classes.isEmpty()) {
            return List.of();
        }
        // Small in-memory join: fetch all needed majors and users in one query each.
        Set<Long> majorIds = classes.stream()
                .map(ClassInfo::getMajorId).collect(Collectors.toSet());
        Set<Long> userIds = new HashSet<>();
        for (ClassInfo c : classes) {
            if (c.getAdvisorId() != null) userIds.add(c.getAdvisorId());
            if (c.getClassRepId() != null) userIds.add(c.getClassRepId());
        }
        Map<Long, String> majorNames = majorMapper.selectBatchIds(majorIds).stream()
                .collect(Collectors.toMap(Major::getId, Major::getName));
        Map<Long, User> users = userIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        return classes.stream()
                .map(c -> new ClassResponse(
                        c.getId(), c.getName(), c.getMajorId(),
                        majorNames.get(c.getMajorId()),
                        c.getAdvisorId(),
                        c.getAdvisorId() == null ? null : displayName(users.get(c.getAdvisorId())),
                        c.getClassRepId(),
                        c.getClassRepId() == null ? null : displayName(users.get(c.getClassRepId()))))
                .toList();
    }

    public void create(ClassRequest request) {
        requireMajorExists(request.getMajorId());
        ensureNameUnique(request.getName(), request.getMajorId(), null);
        validateAdvisor(request.getAdvisorId());
        validateRep(request.getClassRepId());

        ClassInfo classInfo = new ClassInfo();
        classInfo.setName(request.getName());
        classInfo.setMajorId(request.getMajorId());
        classInfo.setAdvisorId(request.getAdvisorId());
        classInfo.setClassRepId(request.getClassRepId());
        classMapper.insert(classInfo);
    }

    public void update(Long id, ClassRequest request) {
        getOrThrow(id);
        requireMajorExists(request.getMajorId());
        ensureNameUnique(request.getName(), request.getMajorId(), id);
        validateAdvisor(request.getAdvisorId());
        validateRep(request.getClassRepId());

        // updateById would SKIP null fields, so unassigning an advisor/rep
        // would silently not work. Set every column explicitly instead.
        LambdaUpdateWrapper<ClassInfo> wrapper = new LambdaUpdateWrapper<ClassInfo>()
                .eq(ClassInfo::getId, id)
                .set(ClassInfo::getName, request.getName())
                .set(ClassInfo::getMajorId, request.getMajorId())
                .set(ClassInfo::getAdvisorId, request.getAdvisorId())
                .set(ClassInfo::getClassRepId, request.getClassRepId());
        classMapper.update(null, wrapper);
    }

    public void delete(Long id) {
        getOrThrow(id);
        Long students = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getClassId, id));
        if (students > 0) {
            throw new BusinessException(2105, "Cannot delete this class: students still belong to it");
        }
        classMapper.deleteById(id);
    }

    /**
     * The class roster (students + class rep) for dropdowns on the
     * base-score and deduction pages. Visible to the class's advisor,
     * the class rep and admins.
     */
    public List<com.evaluation.dto.UserResponse> students(String username, Long classId) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null) {
            throw new BusinessException(2202, "User not found");
        }
        boolean allowed = "ADMIN".equals(user.getRole())
                || AccessScope.isAdvisorOfClass(user, classId, classMapper)
                || ("CLASS_REP".equals(user.getRole()) && classId.equals(user.getClassId()));
        if (!allowed) {
            throw new BusinessException(2603, "You can only see the roster of your own class");
        }
        String className = classNameOf(classId);
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                        .eq(User::getClassId, classId)
                        .and(w -> w.eq(User::getRole, "STUDENT").or().eq(User::getRole, "CLASS_REP"))
                        .orderByAsc(User::getStudentNo))
                .stream()
                .map(s -> new com.evaluation.dto.UserResponse(s.getId(), s.getUsername(),
                        s.getRealName(), s.getRole(), s.getStudentNo(), s.getClassId(),
                        className, s.getEnabled()))
                .toList();
    }

    private String classNameOf(Long classId) {
        ClassInfo classInfo = classMapper.selectById(classId);
        return classInfo == null ? null : classInfo.getName();
    }

    private ClassInfo getOrThrow(Long id) {
        ClassInfo classInfo = classMapper.selectById(id);
        if (classInfo == null) {
            throw new BusinessException(2102, "Class not found");
        }
        return classInfo;
    }

    private void requireMajorExists(Long majorId) {
        if (majorMapper.selectById(majorId) == null) {
            throw new BusinessException(2002, "Major not found");
        }
    }

    private void validateAdvisor(Long advisorId) {
        if (advisorId == null) {
            return;
        }
        User user = userMapper.selectById(advisorId);
        if (user == null || !"ADVISOR".equals(user.getRole())) {
            throw new BusinessException(2103, "The advisor must be a user with role ADVISOR");
        }
    }

    private void validateRep(Long classRepId) {
        if (classRepId == null) {
            return;
        }
        User user = userMapper.selectById(classRepId);
        if (user == null || !"CLASS_REP".equals(user.getRole())) {
            throw new BusinessException(2104, "The class rep must be a user with role CLASS_REP");
        }
    }

    private void ensureNameUnique(String name, Long majorId, Long selfId) {
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getMajorId, majorId)
                .eq(ClassInfo::getName, name);
        if (selfId != null) {
            wrapper.ne(ClassInfo::getId, selfId);
        }
        if (classMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(2101, "A class with this name already exists in the major");
        }
    }

    private String displayName(User user) {
        return user == null ? null : user.getRealName() + " (" + user.getUsername() + ")";
    }
}
