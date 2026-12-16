package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus mapper for the user table. BaseMapper already provides
 * selectOne, selectById, insert, updateById, ... - no SQL files needed.
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
