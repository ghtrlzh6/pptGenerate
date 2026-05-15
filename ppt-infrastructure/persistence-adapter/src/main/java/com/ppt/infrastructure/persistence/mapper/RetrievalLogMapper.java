package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.RetrievalLogDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：retrieval_log 表
 */
@Mapper
public interface RetrievalLogMapper extends BaseMapper<RetrievalLogDO> {
}
