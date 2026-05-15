package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeDocumentDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：knowledge_document 表
 */
@Mapper
public interface KnowledgeDocumentMapper extends BaseMapper<KnowledgeDocumentDO> {
}
