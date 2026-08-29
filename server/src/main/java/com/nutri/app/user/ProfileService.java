package com.nutri.app.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.common.ApiException;
import com.nutri.app.recommend.ActivityLevel;
import com.nutri.app.recommend.Gender;
import com.nutri.app.recommend.Goal;
import com.nutri.app.recommend.NutrientMath;
import com.nutri.app.user.mapper.UserProfileMapper;
import com.nutri.app.weight.WeightService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileMapper userProfileMapper;
    private final WeightService weightService;

    public Optional<UserProfileEntity> latest(Long userId) {
        return Optional.ofNullable(userProfileMapper.selectOne(new LambdaQueryWrapper<UserProfileEntity>()
                .eq(UserProfileEntity::getUserId, userId)
                .orderByDesc(UserProfileEntity::getCreatedAt)
                .orderByDesc(UserProfileEntity::getId)
                .last("LIMIT 1")));
    }

    public UserProfileEntity requireLatest(Long userId) {
        return latest(userId).orElseThrow(() ->
                ApiException.badRequest("请先完成身体指标问卷"));
    }

    /** 每次保存生成新快照，历史保留（体重变化轨迹的兜底数据源）。 */
    public ProfileController.ProfileResp save(Long userId, ProfileController.SaveReq req) {
        int age = NutrientMath.age(req.getBirthYear());
        if (age < 18) {
            // 合规要求（docs/compliance.md）：仅支持成年人
            throw ApiException.badRequest("暂仅支持 18 岁及以上用户使用");
        }
        UserProfileEntity entity = new UserProfileEntity();
        entity.setUserId(userId);
        entity.setGender(req.getGender());
        entity.setBirthYear(req.getBirthYear());
        entity.setHeightCm(req.getHeightCm());
        entity.setWeightKg(req.getWeightKg());
        entity.setActivityLevel(req.getActivityLevel());
        entity.setGoal(req.getGoal());
        entity.setCreatedAt(LocalDateTime.now());
        userProfileMapper.insert(entity);
        return targets(entity);
    }

    public Optional<ProfileController.ProfileResp> respOf(Long userId) {
        return latest(userId).map(this::targets);
    }

    public ProfileController.ProfileResp targets(UserProfileEntity p) {
        return targets(p, effectiveWeightKg(p));
    }

    /** 体重口径：优先取最近一条体重记录，否则用档案体重（记体重后目标自动联动）。 */
    public double effectiveWeightKg(UserProfileEntity p) {
        return weightService.latest(p.getUserId()).orElse(p.getWeightKg());
    }

    public ProfileController.ProfileResp targets(UserProfileEntity p, double weightKg) {
        Gender gender = Gender.of(p.getGender());
        ActivityLevel activity = ActivityLevel.of(p.getActivityLevel());
        Goal goal = Goal.of(p.getGoal());
        double bmr = NutrientMath.bmr(gender, NutrientMath.age(p.getBirthYear()), p.getHeightCm(), weightKg);
        double tdee = NutrientMath.tdee(bmr, activity);
        double target = NutrientMath.targetKcal(gender, bmr, tdee, goal);
        NutrientMath.Macros macros = NutrientMath.macros(target);

        ProfileController.ProfileResp resp = new ProfileController.ProfileResp();
        resp.setGender(p.getGender());
        resp.setBirthYear(p.getBirthYear());
        resp.setHeightCm(p.getHeightCm());
        resp.setWeightKg(p.getWeightKg());
        resp.setActivityLevel(p.getActivityLevel());
        resp.setGoal(p.getGoal());
        resp.setBmr(round1(bmr));
        resp.setTdee(round1(tdee));
        resp.setTargetKcal(round1(target));
        resp.setProteinG(round1(macros.proteinG()));
        resp.setFatG(round1(macros.fatG()));
        resp.setCarbG(round1(macros.carbG()));
        return resp;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
