package com.nutri.app.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.plan.DailyPlanEntity;
import com.nutri.app.plan.mapper.DailyPlanMapper;
import com.nutri.app.plan.mapper.PlanMealMapper;
import com.nutri.app.user.mapper.UserMapper;
import com.nutri.app.user.mapper.UserProfileMapper;
import com.nutri.app.weight.mapper.WeightLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 账号注销：物理删除该用户全部数据（合规要求，docs/compliance.md §2）。
 */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final MealLogMapper mealLogMapper;
    private final WeightLogMapper weightLogMapper;
    private final DailyPlanMapper dailyPlanMapper;
    private final PlanMealMapper planMealMapper;

    @Transactional
    public void deleteAccount(Long userId) {
        mealLogMapper.delete(new LambdaQueryWrapper<com.nutri.app.meallog.MealLogEntity>()
                .eq(com.nutri.app.meallog.MealLogEntity::getUserId, userId));
        weightLogMapper.delete(new LambdaQueryWrapper<com.nutri.app.weight.WeightLogEntity>()
                .eq(com.nutri.app.weight.WeightLogEntity::getUserId, userId));
        List<DailyPlanEntity> plans = dailyPlanMapper.selectList(new LambdaQueryWrapper<DailyPlanEntity>()
                .eq(DailyPlanEntity::getUserId, userId));
        if (!plans.isEmpty()) {
            planMealMapper.delete(new LambdaQueryWrapper<com.nutri.app.plan.PlanMealEntity>()
                    .in(com.nutri.app.plan.PlanMealEntity::getPlanId,
                            plans.stream().map(DailyPlanEntity::getId).toList()));
        }
        dailyPlanMapper.delete(new LambdaQueryWrapper<DailyPlanEntity>()
                .eq(DailyPlanEntity::getUserId, userId));
        userProfileMapper.delete(new LambdaQueryWrapper<UserProfileEntity>()
                .eq(UserProfileEntity::getUserId, userId));
        userMapper.deleteById(userId);
    }
}
