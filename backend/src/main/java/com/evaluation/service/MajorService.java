package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.MajorRequest;
import com.evaluation.dto.MajorResponse;
import com.evaluation.entity.ClassInfo;
import com.evaluation.entity.Major;
import com.evaluation.exception.BusinessException;
import com.evaluation.mapper.ClassMapper;
import com.evaluation.mapper.MajorMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Major CRUD. Only ADMIN may create/update/delete (enforced in the
 * controller with @PreAuthorize); the service holds the business rules:
 * name and code are unique, and a major with classes cannot be deleted.
 */
@Service
public class MajorService {

    private final MajorMapper majorMapper;
    private final ClassMapper classMapper;

    public MajorService(MajorMapper majorMapper, ClassMapper classMapper) {
        this.majorMapper = majorMapper;
        this.classMapper = classMapper;
    }

    public List<MajorResponse> list() {
        return majorMapper.selectList(new LambdaQueryWrapper<Major>().orderByAsc(Major::getId))
                .stream()
                .map(m -> new MajorResponse(m.getId(), m.getName(), m.getCode()))
                .toList();
    }

    public void create(MajorRequest request) {
        ensureUnique(request.getName(), request.getCode(), null);
        Major major = new Major();
        major.setName(request.getName());
        major.setCode(request.getCode());
        majorMapper.insert(major);
    }

    public void update(Long id, MajorRequest request) {
        getOrThrow(id);
        ensureUnique(request.getName(), request.getCode(), id);
        Major major = new Major();
        major.setId(id);
        major.setName(request.getName());
        major.setCode(request.getCode());
        majorMapper.updateById(major);
    }

    public void delete(Long id) {
        getOrThrow(id);
        Long classes = classMapper.selectCount(new LambdaQueryWrapper<ClassInfo>()
                .eq(ClassInfo::getMajorId, id));
        if (classes > 0) {
            throw new BusinessException(2003, "Cannot delete this major: classes still belong to it");
        }
        majorMapper.deleteById(id);
    }

    private Major getOrThrow(Long id) {
        Major major = majorMapper.selectById(id);
        if (major == null) {
            throw new BusinessException(2002, "Major not found");
        }
        return major;
    }

    /** Name OR code must be unique across the whole table (the DB enforces this too). */
    private void ensureUnique(String name, String code, Long selfId) {
        LambdaQueryWrapper<Major> wrapper = new LambdaQueryWrapper<Major>()
                .and(w -> w.eq(Major::getName, name).or().eq(Major::getCode, code));
        if (selfId != null) {
            wrapper.ne(Major::getId, selfId);
        }
        if (majorMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(2001, "Major name or code already exists");
        }
    }
}
