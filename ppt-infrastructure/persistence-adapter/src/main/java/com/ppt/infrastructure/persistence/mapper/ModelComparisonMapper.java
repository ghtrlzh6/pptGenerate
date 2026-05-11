package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.ModelComparisonDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：model_comparison 表
 */
@Mapper
public interface ModelComparisonMapper extends BaseMapper<ModelComparisonDO> {
}
