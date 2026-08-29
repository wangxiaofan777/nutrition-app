package com.nutri.app.recipe;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.common.ApiResponse;
import com.nutri.app.recipe.mapper.RecipeMapper;
import com.nutri.app.recommend.MealType;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recipes")
@RequiredArgsConstructor
public class RecipeController {

    private final RecipeMapper recipeMapper;

    /** 菜谱搜索（自选记录用）；mealType 非空时同时匹配该餐与通用菜。 */
    @GetMapping
    public ApiResponse<List<RecipeEntity>> search(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false) Integer mealType) {
        LambdaQueryWrapper<RecipeEntity> qw = new LambdaQueryWrapper<RecipeEntity>()
                .eq(RecipeEntity::getStatus, 1);
        if (keyword != null && !keyword.isBlank()) {
            qw.like(RecipeEntity::getName, keyword.trim());
        }
        if (mealType != null) {
            int code = MealType.of(mealType).getCode();
            if (code != MealType.COMMON.getCode()) {
                qw.in(RecipeEntity::getMealType, code, MealType.COMMON.getCode());
            }
        }
        qw.last("LIMIT 50");
        return ApiResponse.ok(recipeMapper.selectList(qw));
    }
}
