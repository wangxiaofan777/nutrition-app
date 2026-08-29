package com.nutri.app.recipe;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 菜谱：营养值为每份估算值（docs/algorithm.md §3）。
 */
@Data
@TableName("t_recipe")
public class RecipeEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String name;

    /** 0通用 1早 2午 3晚 */
    private Integer mealType;

    private Double kcal;

    private Double proteinG;

    private Double fatG;

    private Double carbG;

    /** 膳食宝塔大类：1谷薯 2蔬菜 3水果 4肉蛋 5水产 6奶豆 7混合 */
    private Integer category;

    private Integer cookMinutes;

    private String tags;

    private Integer status;
}
