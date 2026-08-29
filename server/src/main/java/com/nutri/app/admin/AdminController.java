package com.nutri.app.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nutri.app.common.ApiException;
import com.nutri.app.common.ApiResponse;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.plan.mapper.DailyPlanMapper;
import com.nutri.app.recipe.RecipeEntity;
import com.nutri.app.recipe.mapper.RecipeMapper;
import com.nutri.app.user.UserEntity;
import com.nutri.app.user.UserProfileEntity;
import com.nutri.app.user.mapper.UserMapper;
import com.nutri.app.user.mapper.UserProfileMapper;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Validated
public class AdminController {

    private final RecipeMapper recipeMapper;
    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final DailyPlanMapper dailyPlanMapper;
    private final MealLogMapper mealLogMapper;

    public record Paged<T>(long page, long size, long total, List<T> rows) {
    }

    public record AdminStats(long userCount, long profileCount, long todayPlanCount,
                             long logCount, long recipeCount, long activeRecipeCount) {
    }

    public record AdminUserRow(Long id, String openId, String nickname, LocalDateTime createdAt,
                               Double latestWeightKg, Integer goal, LocalDate profileSavedAt) {
    }

    @Data
    public static class RecipeSaveReq {
        @NotBlank(message = "菜名不能为空")
        private String name;
        @NotNull(message = "餐次不能为空")
        @Min(value = 0, message = "餐次不合法")
        @Max(value = 3, message = "餐次不合法")
        private Integer mealType;
        @NotNull(message = "热量不能为空")
        @DecimalMin(value = "0", message = "热量不合法")
        private Double kcal;
        @NotNull(message = "蛋白不能为空")
        @DecimalMin(value = "0", message = "蛋白不合法")
        private Double proteinG;
        @NotNull(message = "脂肪不能为空")
        @DecimalMin(value = "0", message = "脂肪不合法")
        private Double fatG;
        @NotNull(message = "碳水不能为空")
        @DecimalMin(value = "0", message = "碳水不合法")
        private Double carbG;
        @NotNull(message = "类别不能为空")
        @Min(value = 1, message = "类别不合法")
        @Max(value = 7, message = "类别不合法")
        private Integer category;
        @NotNull(message = "烹饪时长不能为空")
        @Min(value = 0, message = "烹饪时长不合法")
        private Integer cookMinutes;
        private String tags;
        @NotNull(message = "状态不能为空")
        @Min(value = 0, message = "状态不合法")
        @Max(value = 1, message = "状态不合法")
        private Integer status;
    }

    // ---------- 菜谱管理 ----------

    @GetMapping("/recipes")
    public ApiResponse<Paged<RecipeEntity>> recipes(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer mealType,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<RecipeEntity> qw = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.like(RecipeEntity::getName, keyword.trim());
        }
        if (mealType != null) {
            qw.eq(RecipeEntity::getMealType, mealType);
        }
        if (status != null) {
            qw.eq(RecipeEntity::getStatus, status);
        }
        qw.orderByDesc(RecipeEntity::getStatus)
                .orderByAsc(RecipeEntity::getMealType)
                .orderByAsc(RecipeEntity::getName);
        Page<RecipeEntity> p = recipeMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);
        return ApiResponse.ok(new Paged<>(p.getCurrent(), p.getSize(), p.getTotal(), p.getRecords()));
    }

    @PostMapping("/recipes")
    public ApiResponse<RecipeEntity> create(@Validated @RequestBody RecipeSaveReq req) {
        RecipeEntity entity = new RecipeEntity();
        apply(req, entity);
        recipeMapper.insert(entity);
        return ApiResponse.ok(entity);
    }

    @PutMapping("/recipes/{id}")
    public ApiResponse<RecipeEntity> update(@PathVariable Long id,
                                            @Validated @RequestBody RecipeSaveReq req) {
        RecipeEntity entity = recipeMapper.selectById(id);
        if (entity == null) {
            throw ApiException.notFound("菜谱不存在");
        }
        apply(req, entity);
        recipeMapper.updateById(entity);
        return ApiResponse.ok(entity);
    }

    /** 下架（软删除）：历史打卡与方案里存的是快照，不做物理删除。 */
    @DeleteMapping("/recipes/{id}")
    public ApiResponse<Void> offline(@PathVariable Long id) {
        RecipeEntity entity = recipeMapper.selectById(id);
        if (entity == null) {
            throw ApiException.notFound("菜谱不存在");
        }
        entity.setStatus(0);
        recipeMapper.updateById(entity);
        return ApiResponse.ok();
    }

    // ---------- 看板与用户 ----------

    @GetMapping("/stats")
    public ApiResponse<AdminStats> stats() {
        return ApiResponse.ok(new AdminStats(
                nz(userMapper.selectCount(null)),
                nz(userProfileMapper.selectCount(null)),
                nz(dailyPlanMapper.selectCount(new LambdaQueryWrapper<com.nutri.app.plan.DailyPlanEntity>()
                        .eq(com.nutri.app.plan.DailyPlanEntity::getPlanDate, LocalDate.now()))),
                nz(mealLogMapper.selectCount(null)),
                nz(recipeMapper.selectCount(null)),
                nz(recipeMapper.selectCount(new LambdaQueryWrapper<RecipeEntity>()
                        .eq(RecipeEntity::getStatus, 1)))));
    }

    @GetMapping("/users")
    public ApiResponse<Paged<AdminUserRow>> users(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String q) {
        LambdaQueryWrapper<UserEntity> qw = new LambdaQueryWrapper<>();
        if (q != null && !q.isBlank()) {
            String kw = q.trim();
            qw.and(w -> w.like(UserEntity::getNickname, kw).or().like(UserEntity::getOpenId, kw));
        }
        qw.orderByDesc(UserEntity::getCreatedAt);
        Page<UserEntity> p = userMapper.selectPage(new Page<>(page, Math.min(size, 100)), qw);

        Map<Long, UserProfileEntity> latestProfile = new HashMap<>();
        List<Long> ids = p.getRecords().stream().map(UserEntity::getId).toList();
        if (!ids.isEmpty()) {
            List<UserProfileEntity> profiles = userProfileMapper.selectList(
                    new LambdaQueryWrapper<UserProfileEntity>()
                            .in(UserProfileEntity::getUserId, ids)
                            .orderByDesc(UserProfileEntity::getCreatedAt)
                            .orderByDesc(UserProfileEntity::getId));
            for (UserProfileEntity prof : profiles) {
                latestProfile.putIfAbsent(prof.getUserId(), prof);
            }
        }
        List<AdminUserRow> rows = p.getRecords().stream().map(u -> {
            UserProfileEntity prof = latestProfile.get(u.getId());
            return new AdminUserRow(u.getId(), u.getOpenId(), u.getNickname(), u.getCreatedAt(),
                    prof == null ? null : prof.getWeightKg(),
                    prof == null ? null : prof.getGoal(),
                    prof == null ? null : prof.getCreatedAt().toLocalDate());
        }).toList();
        return ApiResponse.ok(new Paged<>(p.getCurrent(), p.getSize(), p.getTotal(), rows));
    }

    private void apply(RecipeSaveReq req, RecipeEntity entity) {
        entity.setName(req.getName().trim());
        entity.setMealType(req.getMealType());
        entity.setKcal(req.getKcal());
        entity.setProteinG(req.getProteinG());
        entity.setFatG(req.getFatG());
        entity.setCarbG(req.getCarbG());
        entity.setCategory(req.getCategory());
        entity.setCookMinutes(req.getCookMinutes());
        entity.setTags(req.getTags() == null ? "" : req.getTags().trim());
        entity.setStatus(req.getStatus());
    }

    private static long nz(Long v) {
        return v == null ? 0 : v;
    }
}
