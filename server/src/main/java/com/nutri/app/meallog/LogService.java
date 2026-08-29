package com.nutri.app.meallog;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.common.ApiException;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.plan.PlanService;
import com.nutri.app.recipe.RecipeEntity;
import com.nutri.app.recipe.mapper.RecipeMapper;
import com.nutri.app.recommend.MealType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LogService {

    private final MealLogMapper mealLogMapper;
    private final RecipeMapper recipeMapper;
    private final PlanService planService;

    public MealLogEntity checkin(Long userId, LogController.CheckinReq req) {
        RecipeEntity recipe = recipeMapper.selectById(req.getRecipeId());
        if (recipe == null || recipe.getStatus() == null || recipe.getStatus() != 1) {
            throw ApiException.notFound("菜谱不存在或已下架");
        }
        double portion = req.getPortionPermille() == null ? 1.0 : req.getPortionPermille() / 1000.0;
        if (portion <= 0 || portion > 2.5) {
            throw ApiException.badRequest("分量不合法");
        }
        MealLogEntity log = new MealLogEntity();
        log.setUserId(userId);
        log.setLogDate(req.getDate() == null ? LocalDate.now() : req.getDate());
        log.setMealType(req.getMealType());
        log.setRecipeId(recipe.getId());
        log.setRecipeName(recipe.getName());
        log.setSource(sourceOf(userId, log.getLogDate(), req.getMealType(), recipe.getId()));
        log.setPortion(portion);
        log.setKcal(nz(recipe.getKcal()) * portion);
        log.setProteinG(nz(recipe.getProteinG()) * portion);
        log.setFatG(nz(recipe.getFatG()) * portion);
        log.setCarbG(nz(recipe.getCarbG()) * portion);
        log.setCategory(recipe.getCategory() == null ? 7 : recipe.getCategory());
        log.setCreatedAt(LocalDateTime.now());
        mealLogMapper.insert(log);
        return log;
    }

    public List<MealLogEntity> dayLogs(Long userId, LocalDate date) {
        return mealLogMapper.selectList(new LambdaQueryWrapper<MealLogEntity>()
                .eq(MealLogEntity::getUserId, userId)
                .eq(MealLogEntity::getLogDate, date)
                .orderByAsc(MealLogEntity::getMealType)
                .orderByAsc(MealLogEntity::getCreatedAt));
    }

    /** 来自今日方案的推荐（主推或备选）→ source=1，否则视为自选。 */
    private int sourceOf(Long userId, LocalDate date, int mealType, long recipeId) {
        try {
            PlanService.DayPlanResp plan = planService.todayPlan(userId, false);
            if (plan != null && date.equals(plan.planDate())) {
                return plan.meals().stream()
                        .filter(m -> m.mealType() == mealType)
                        .findFirst()
                        .map(m -> m.options().stream().anyMatch(o -> o.recipeId() == recipeId))
                        .orElse(false) ? 1 : 2;
            }
        } catch (ApiException ignored) {
            // 未建档也允许手动记录
        }
        return 2;
    }

    private static double nz(Double v) {
        return v == null ? 0 : v;
    }
}
