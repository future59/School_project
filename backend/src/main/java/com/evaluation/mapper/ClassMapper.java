package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.ClassInfo;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the class table. */
@Mapper
public interface ClassMapper extends BaseMapper<ClassInfo> {
}
