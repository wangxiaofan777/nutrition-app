package com.nutri.app.meallog;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_meal_log")
public class MealLogEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private LocalDate logDate;

    /** 1早 2午 3晚 */
    private Integer mealType;

    private Long recipeId;

    private String recipeName;

    /** 1推荐打卡 2自选菜谱 */
    private Integer source;

    private Double portion;

    private Double kcal;

    private Double proteinG;

    private Double fatG;

    private Double carbG;

    private Integer category;

    private LocalDateTime createdAt;
}
