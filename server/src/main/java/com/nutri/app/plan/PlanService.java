package com.nutri.app.plan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nutri.app.common.ApiException;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.recipe.RecipeEntity;
import com.nutri.app.recipe.mapper.RecipeMapper;
import com.nutri.app.recommend.MealType;
import com.nutri.app.recommend.NutrientMath;
import com.nutri.app.recommend.RecommendEngine;
import com.nutri.app.user.ProfileService;
import com.nutri.app.user.UserProfileEntity;
import com.nutri.app.plan.mapper.DailyPlanMapper;
import com.nutri.app.plan.mapper.PlanMealMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private static final int OPTIONS_PER_MEAL = 3;
    private static final int RECENT_DAYS = 3;

    private final ProfileService profileService;
    private final RecipeMapper recipeMapper;
    private final DailyPlanMapper dailyPlanMapper;
    private final PlanMealMapper planMealMapper;
    private final MealLogMapper mealLogMapper;
    private final ObjectMapper objectMapper;

    /** 备选方案（主推 + 备选共用），存入 t_plan_meal.options_json */
    public record Option(long recipeId, String name, double kcal, double proteinG,
                         double fatG, double carbG, int cookMinutes, String tags) {
    }

    public record MealResp(long id, int mealType, String label, double targetKcal,
                           Option chosen, List<Option> options) {
    }

    public record DayPlanResp(long planId, LocalDate planDate, double targetKcal,
                              double proteinG, double fatG, double carbG, List<MealResp> meals) {
    }

    public DayPlanResp todayPlan(Long userId, boolean force) {
        LocalDate today = LocalDate.now();
        DailyPlanEntity existing = findPlan(userId, today);
        if (existing == null) {
            try {
                return buildResp(create(userId, today));
            } catch (DuplicateKeyException e) {
                // 并发下另一请求已生成，复用之
                existing = findPlan(userId, today);
                if (existing == null) {
                    throw e;
                }
            }
        }
        DayPlanResp resp = buildResp(existing);
        if (force || resp.meals().isEmpty()) {
            // meals 为空说明上次生成中断，自愈重建
            regenerate(userId, existing);
            resp = buildResp(existing);
        }
        return resp;
    }

    /** 换一换：只能切到该餐的备选之一。 */
    @Transactional
    public MealResp swap(Long userId, long planMealId, long recipeId) {
        PlanMealEntity meal = planMealMapper.selectById(planMealId);
        if (meal == null) {
            throw ApiException.notFound("方案不存在");
        }
        DailyPlanEntity plan = dailyPlanMapper.selectById(meal.getPlanId());
        if (plan == null || !plan.getUserId().equals(userId)) {
            throw ApiException.forbidden("无权操作该方案");
        }
        List<Option> options = parseOptions(meal.getOptionsJson());
        Option target = options.stream()
                .filter(o -> o.recipeId() == recipeId)
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("只能切换到当餐的推荐备选"));
        meal.setChosenRecipeId(recipeId);
        planMealMapper.updateById(meal);
        return toMealResp(meal, target, options);
    }

    private DailyPlanEntity findPlan(Long userId, LocalDate date) {
        return dailyPlanMapper.selectOne(new LambdaQueryWrapper<DailyPlanEntity>()
                .eq(DailyPlanEntity::getUserId, userId)
                .eq(DailyPlanEntity::getPlanDate, date));
    }

    private DailyPlanEntity create(Long userId, LocalDate date) {
        UserProfileEntity profile = profileService.requireLatest(userId);
        var resp = profileService.targets(profile);
        DailyPlanEntity plan = new DailyPlanEntity();
        plan.setUserId(userId);
        plan.setPlanDate(date);
        plan.setTargetKcal(resp.getTargetKcal());
        plan.setBmr(resp.getBmr());
        plan.setTdee(resp.getTdee());
        plan.setProteinG(resp.getProteinG());
        plan.setFatG(resp.getFatG());
        plan.setCarbG(resp.getCarbG());
        plan.setStatus(1);
        plan.setCreatedAt(LocalDateTime.now());
        dailyPlanMapper.insert(plan);
        insertMeals(userId, plan);
        return plan;
    }

    private void regenerate(Long userId, DailyPlanEntity plan) {
        // 指标可能已变化（如记了体重触发联动），方案头需按最新指标重算
        UserProfileEntity profile = profileService.requireLatest(userId);
        var resp = profileService.targets(profile);
        plan.setTargetKcal(resp.getTargetKcal());
        plan.setBmr(resp.getBmr());
        plan.setTdee(resp.getTdee());
        plan.setProteinG(resp.getProteinG());
        plan.setFatG(resp.getFatG());
        plan.setCarbG(resp.getCarbG());
        dailyPlanMapper.updateById(plan);
        planMealMapper.delete(new LambdaQueryWrapper<PlanMealEntity>()
                .eq(PlanMealEntity::getPlanId, plan.getId()));
        insertMeals(userId, plan);
    }

    private void insertMeals(Long userId, DailyPlanEntity plan) {
        List<RecipeEntity> pool = recipeMapper.selectList(new LambdaQueryWrapper<RecipeEntity>()
                .eq(RecipeEntity::getStatus, 1));
        List<RecommendEngine.Candidate> candidates = pool.stream().map(r ->
                new RecommendEngine.Candidate(r.getId(), r.getName(),
                        r.getMealType() == null ? 0 : r.getMealType(),
                        r.getKcal() == null ? 0 : r.getKcal(),
                        nz(r.getProteinG()), nz(r.getFatG()), nz(r.getCarbG()),
                        r.getCategory() == null ? 7 : r.getCategory(),
                        r.getCookMinutes() == null ? 15 : r.getCookMinutes(),
                        r.getTags() == null ? "" : r.getTags())).toList();
        Set<Long> recentIds = new HashSet<>(mealLogMapper.selectRecentRecipeIds(
                userId, plan.getPlanDate().minusDays(RECENT_DAYS)));

        for (MealType meal : new MealType[]{MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER}) {
            double mealTarget = NutrientMath.mealKcal(plan.getTargetKcal(), meal);
            long seed = (long) Objects.hash(userId, plan.getPlanDate(), meal.getCode()) * 31 + meal.getCode();
            List<RecommendEngine.Candidate> picked =
                    RecommendEngine.select(candidates, meal, plan.getTargetKcal(), recentIds, OPTIONS_PER_MEAL, seed);
            if (picked.isEmpty()) {
                throw ApiException.badRequest("菜谱库缺少 " + meal.getLabel() + " 数据，请先补充内容");
            }
            List<Option> options = picked.stream().map(c ->
                    new Option(c.id(), c.name(), c.kcal(), c.proteinG(), c.fatG(), c.carbG(),
                            c.cookMinutes(), c.tags())).toList();
            PlanMealEntity entity = new PlanMealEntity();
            entity.setPlanId(plan.getId());
            entity.setMealType(meal.getCode());
            entity.setTargetKcal(round1(mealTarget));
            entity.setChosenRecipeId(options.get(0).recipeId());
            entity.setOptionsJson(toJson(options));
            planMealMapper.insert(entity);
        }
    }

    private DayPlanResp buildResp(DailyPlanEntity plan) {
        List<PlanMealEntity> meals = planMealMapper.selectList(new LambdaQueryWrapper<PlanMealEntity>()
                .eq(PlanMealEntity::getPlanId, plan.getId())
                .orderByAsc(PlanMealEntity::getMealType));
        List<MealResp> respMeals = new ArrayList<>();
        for (PlanMealEntity m : meals) {
            List<Option> options = parseOptions(m.getOptionsJson());
            Option chosen = options.stream()
                    .filter(o -> o.recipeId() == (m.getChosenRecipeId() == null ? -1 : m.getChosenRecipeId()))
                    .findFirst()
                    .orElse(options.isEmpty() ? null : options.get(0));
            respMeals.add(toMealResp(m, chosen, options));
        }
        return new DayPlanResp(plan.getId(), plan.getPlanDate(), plan.getTargetKcal(),
                plan.getProteinG(), plan.getFatG(), plan.getCarbG(), respMeals);
    }

    private MealResp toMealResp(PlanMealEntity m, Option chosen, List<Option> options) {
        return new MealResp(m.getId(), m.getMealType(),
                MealType.of(m.getMealType()).getLabel(), m.getTargetKcal(), chosen, options);
    }

    private List<Option> parseOptions(String json) {
        try {
            return objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Option.class));
        } catch (JsonProcessingException e) {
            log.error("bad options_json", e);
            return List.of();
        }
    }

    private String toJson(List<Option> options) {
        try {
            return objectMapper.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("serialize options failed", e);
        }
    }

    private static double nz(Double v) {
        return v == null ? 0 : v;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
