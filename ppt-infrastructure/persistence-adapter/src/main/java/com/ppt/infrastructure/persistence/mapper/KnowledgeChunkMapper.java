package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeChunkDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：knowledge_chunk 表
 */
@Mapper
public interface KnowledgeChunkMapper extends BaseMapper<KnowledgeChunkDO> {
}
