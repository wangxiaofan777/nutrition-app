package com.nutri.app.recommend;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * 规则选菜引擎：按「热量贴合 + 宏量结构 + 多样性」打分，取分最低的 count 道。
 * 评分口径见 docs/algorithm.md。纯函数，不依赖 Spring。
 */
public final class RecommendEngine {

    private static final double RECENT_PENALTY = 0.5;
    private static final double MACRO_WEIGHT = 0.5;
    /** 每日抖动幅度：让不同日期即使数据相同也排出不完全相同的菜单 */
    private static final double DAY_JITTER = 0.15;

    private RecommendEngine() {
    }

    /** 菜谱候选（与存储解耦，方便单测） */
    public record Candidate(long id, String name, int mealType, double kcal,
                            double proteinG, double fatG, double carbG,
                            int category, int cookMinutes, String tags) {
    }

    /**
     * @param pool        候选菜谱（通常已按 status=1 过滤）
     * @param meal        目标餐次（COMMON 的菜谱任何餐都可用）
     * @param targetKcal  当日目标热量（不是该餐的）
     * @param recentIds   近 N 天吃过的菜谱 id（降低重复）
     * @param count       需要的候选数（v1 = 3：1 主推 + 2 备选）
     * @param seed        当日种子（userId+日期+餐次），同一天结果稳定、跨天有差异
     */
    public static List<Candidate> select(List<Candidate> pool, MealType meal, double targetKcal,
                                         Set<Long> recentIds, int count, long seed) {
        double mealTarget = NutrientMath.mealKcal(targetKcal, meal);
        return pool.stream()
                .filter(c -> c.mealType() == MealType.COMMON.getCode() || c.mealType() == meal.getCode())
                .sorted(Comparator.comparingDouble(c -> score(c, mealTarget, recentIds, seed)))
                .limit(count)
                .toList();
    }

    static double score(Candidate c, double mealTargetKcal, Set<Long> recentIds, long seed) {
        double kcalDev = Math.abs(c.kcal() - mealTargetKcal) / Math.max(mealTargetKcal, 1);
        return kcalDev + MACRO_WEIGHT * macroDeviation(c)
                + (recentIds != null && recentIds.contains(c.id()) ? RECENT_PENALTY : 0)
                + dayJitter(seed, c.id());
    }

    /** 三大营养素供能占比与 50/25/25 的偏差和。 */
    static double macroDeviation(Candidate c) {
        double proteinKcal = c.proteinG() * 4;
        double fatKcal = c.fatG() * 9;
        double carbKcal = c.carbG() * 4;
        double total = proteinKcal + fatKcal + carbKcal;
        if (total <= 0) {
            return 1;
        }
        return Math.abs(proteinKcal / total - NutrientMath.PROTEIN_RATIO)
                + Math.abs(fatKcal / total - NutrientMath.FAT_RATIO)
                + Math.abs(carbKcal / total - NutrientMath.CARB_RATIO);
    }

    /** 由 (当日种子, 菜谱 id) 派生的确定性伪随机抖动，范围 [0, DAY_JITTER)。 */
    static double dayJitter(long seed, long id) {
        long x = seed * 1000003L + id * 31L + 7L;
        x ^= x >>> 33;
        x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33;
        return (Math.abs(x % 1000) / 1000.0) * DAY_JITTER;
    }
}
