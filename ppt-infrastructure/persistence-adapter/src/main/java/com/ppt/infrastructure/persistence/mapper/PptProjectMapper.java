package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.PptProjectDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：ppt_project 表
 */
@Mapper
public interface PptProjectMapper extends BaseMapper<PptProjectDO> {
}
