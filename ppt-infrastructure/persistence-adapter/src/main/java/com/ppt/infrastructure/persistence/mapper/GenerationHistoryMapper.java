package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.GenerationHistoryDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：generation_history 表
 */
@Mapper
public interface GenerationHistoryMapper extends BaseMapper<GenerationHistoryDO> {
}
