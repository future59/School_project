package com.evaluation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.evaluation.entity.Attachment;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis-Plus mapper for the attachment table. */
@Mapper
public interface AttachmentMapper extends BaseMapper<Attachment> {
}
