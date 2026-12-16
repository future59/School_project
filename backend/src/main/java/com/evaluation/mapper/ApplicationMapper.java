package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.Application;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the application table. */
@Mapper
public interface ApplicationMapper extends BaseMapper<Application> {
}
