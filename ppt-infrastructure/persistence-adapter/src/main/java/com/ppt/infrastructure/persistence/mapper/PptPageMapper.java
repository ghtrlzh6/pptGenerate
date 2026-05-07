package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.PptPageDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：ppt_page 表
 */
@Mapper
public interface PptPageMapper extends BaseMapper<PptPageDO> {
}
