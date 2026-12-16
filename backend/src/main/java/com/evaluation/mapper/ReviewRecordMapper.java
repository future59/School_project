package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.ReviewRecord;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the review_record table. */
@Mapper
public interface ReviewRecordMapper extends BaseMapper<ReviewRecord> {
}
