package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** MyBatis-Plus mapper for the category table. */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * How many applications use this category. Needed before deleting:
     * a category that has applications must not disappear from under them.
     * (The application entity arrives in Stage 6 - this plain count avoids
     * needing it here.)
     */
    @Select("SELECT COUNT(*) FROM application WHERE category_id = #{categoryId}")
    long countApplications(@Param("categoryId") Long categoryId);
}
