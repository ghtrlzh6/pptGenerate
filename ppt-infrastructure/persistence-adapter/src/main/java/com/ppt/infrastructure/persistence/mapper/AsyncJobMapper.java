package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.AsyncJobDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：async_job 表
 */
@Mapper
public interface AsyncJobMapper extends BaseMapper<AsyncJobDO> {
}
