package com.nutri.app.recipe.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nutri.app.recipe.RecipeEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RecipeMapper extends BaseMapper<RecipeEntity> {
}
