package com.nutri.app.meallog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nutri.app.meallog.MealLogEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface MealLogMapper extends BaseMapper<MealLogEntity> {

    @Select("SELECT DISTINCT recipe_id FROM t_meal_log "
            + "WHERE user_id = #{userId} AND log_date >= #{since} AND recipe_id IS NOT NULL")
    List<Long> selectRecentRecipeIds(@Param("userId") Long userId, @Param("since") LocalDate since);
}
