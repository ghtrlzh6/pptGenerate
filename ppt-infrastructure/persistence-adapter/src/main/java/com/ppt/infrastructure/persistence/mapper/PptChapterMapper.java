package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.PptChapterDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * MyBatis-Plus Mapper：ppt_chapter 表
 */
@Mapper
public interface PptChapterMapper extends BaseMapper<PptChapterDO> {
}
