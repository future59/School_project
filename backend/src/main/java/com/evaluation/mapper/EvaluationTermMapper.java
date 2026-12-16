package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.EvaluationTerm;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the evaluation_term table. */
@Mapper
public interface EvaluationTermMapper extends BaseMapper<EvaluationTerm> {
}
