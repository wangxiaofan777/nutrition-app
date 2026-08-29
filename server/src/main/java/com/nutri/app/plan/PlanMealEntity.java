package com.nutri.app.plan;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_plan_meal")
public class PlanMealEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long planId;

    /** 1早 2午 3晚 */
    private Integer mealType;

    private Double targetKcal;

    private Long chosenRecipeId;

    /** JSON 数组：[{recipeId,name,kcal,proteinG,fatG,carbG,cookMinutes,tags}]，1 主推 + 2 备选 */
    private String optionsJson;
}
