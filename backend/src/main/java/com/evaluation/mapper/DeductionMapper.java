package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.Deduction;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the deduction table. */
@Mapper
public interface DeductionMapper extends BaseMapper<Deduction> {
}
