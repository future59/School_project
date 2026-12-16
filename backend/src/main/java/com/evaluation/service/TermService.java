package com.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.evaluation.dto.TermResponse;
import com.evaluation.entity.EvaluationTerm;
import com.evaluation.mapper.EvaluationTermMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read-only term list for dropdowns (design decision D6:
 * all data belongs to an evaluation term).
 */
@Service
public class TermService {

    private final EvaluationTermMapper termMapper;

    public TermService(EvaluationTermMapper termMapper) {
        this.termMapper = termMapper;
    }

    public List<TermResponse> list() {
        return termMapper.selectList(new LambdaQueryWrapper<EvaluationTerm>()
                        .orderByAsc(EvaluationTerm::getId))
                .stream()
                .map(t -> new TermResponse(t.getId(), t.getAcademicYear(),
                        t.getSemester(), Boolean.TRUE.equals(t.getIsActive())))
                .toList();
    }
}
