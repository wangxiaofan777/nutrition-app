package com.nutri.app.recommend;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NutrientMathTest {

    @Test
    void bmrMatchesMifflinStJeor() {
        // 30 岁男性 175cm/75kg → 10*75+6.25*175-5*30+5 = 1698.75
        assertEquals(1698.75, NutrientMath.bmr(Gender.MALE, 30, 175, 75), 0.01);
        // 30 岁女性 160cm/55kg → 10*55+6.25*160-5*30-161 = 1239
        assertEquals(1239.0, NutrientMath.bmr(Gender.FEMALE, 30, 160, 55), 0.01);
    }

    @Test
    void tdeeAppliesActivityFactor() {
        double bmr = 1500;
        assertEquals(bmr * 1.2, NutrientMath.tdee(bmr, ActivityLevel.SEDENTARY), 0.01);
        assertEquals(bmr * 1.55, NutrientMath.tdee(bmr, ActivityLevel.MODERATE), 0.01);
    }

    @Test
    void cutRespectsSafetyFloor() {
        // 女性低 TDEE 时，下限取 max(1200, BMR) = 1200
        double target = NutrientMath.targetKcal(Gender.FEMALE, 1100, 1320, Goal.CUT);
        assertEquals(1200, target, 0.01);
        // 正常情况按 TDEE×0.8
        double normal = NutrientMath.targetKcal(Gender.MALE, 1600, 2000, Goal.CUT);
        assertEquals(1600, normal, 0.01);
        // 维持等于 TDEE；增肌 ×1.1
        assertEquals(2000, NutrientMath.targetKcal(Gender.MALE, 1600, 2000, Goal.MAINTAIN), 0.01);
        assertEquals(2200, NutrientMath.targetKcal(Gender.MALE, 1600, 2000, Goal.BULK), 0.01);
    }

    @Test
    void macroSplitIs502525() {
        NutrientMath.Macros m = NutrientMath.macros(2000);
        assertEquals(125, m.proteinG(), 0.01);  // 2000*0.25/4
        assertEquals(55.56, m.fatG(), 0.01);    // 2000*0.25/9
        assertEquals(250, m.carbG(), 0.01);     // 2000*0.5/4
    }

    @Test
    void mealShareSplits3403() {
        assertEquals(540, NutrientMath.mealKcal(1800, MealType.BREAKFAST), 0.01);
        assertEquals(720, NutrientMath.mealKcal(1800, MealType.LUNCH), 0.01);
        assertEquals(540, NutrientMath.mealKcal(1800, MealType.DINNER), 0.01);
    }

    @Test
    void ageUsesCurrentYear() {
        int year = java.time.Year.now().getValue();
        assertEquals(year - 1990, NutrientMath.age(1990));
    }

    @Test
    void recommendEnginePrefersKcalFitAndPenalizesRecent() {
        double target = 2000;
        var fit = new RecommendEngine.Candidate(1, "贴合", 2, 700, 35, 15, 80, 4, 20, "");
        var off = new RecommendEngine.Candidate(2, "偏离", 2, 1200, 20, 40, 140, 1, 30, "");
        var recentFit = new RecommendEngine.Candidate(3, "昨天吃过", 2, 700, 35, 15, 80, 4, 20, "");

        var picked = RecommendEngine.select(List.of(fit, off, recentFit), MealType.LUNCH, target,
                java.util.Set.of(3L), 2);
        assertEquals(List.of(1L, 3L), picked.stream().map(RecommendEngine.Candidate::id).toList());
        assertTrue(RecommendEngine.score(fit, 800, java.util.Set.of())
                < RecommendEngine.score(off, 800, java.util.Set.of()));
    }
}
