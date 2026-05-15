package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.PptPageContentDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：ppt_page_content 表
 */
@Mapper
public interface PptPageContentMapper extends BaseMapper<PptPageContentDO> {
}
