package com.ppt.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ppt.infrastructure.persistence.dataobject.PromptTemplateDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis-Plus Mapper：prompt_template 表
 */
@Mapper
public interface PromptTemplateMapper extends BaseMapper<PromptTemplateDO> {

    /**
     * 按生成类型 + 策略 + 语言查询启用的模板（最新版本）
     */
    @Select("SELECT * FROM prompt_template " +
            "WHERE gen_type = #{genType} " +
            "  AND prompt_strategy = #{strategy} " +
            "  AND language = #{language} " +
            "  AND is_active = 1 " +
            "ORDER BY version DESC " +
            "LIMIT 1")
    PromptTemplateDO findActiveByTypeStrategyLang(@Param("genType") String genType,
                                                  @Param("strategy") String strategy,
                                                  @Param("language") String language);
}
