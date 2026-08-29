package com.nutri.app.recommend;

/**
 * 热量与营养计算公式（Mifflin-St Jeor BMR / TDEE / 目标热量 / 宏量营养素 / 分餐）。
 * 设计依据见 docs/algorithm.md。纯函数，不依赖 Spring。
 */
public final class NutrientMath {

    public static final double PROTEIN_RATIO = 0.25;
    public static final double FAT_RATIO = 0.25;
    public static final double CARB_RATIO = 0.50;

    /** 减脂期安全下限：女性 1200 / 男性 1500 kcal */
    private static final double FLOOR_FEMALE = 1200;
    private static final double FLOOR_MALE = 1500;

    private NutrientMath() {
    }

    public static int age(int birthYear) {
        return java.time.Year.now().getValue() - birthYear;
    }

    public static double bmr(Gender gender, int age, double heightCm, double weightKg) {
        double base = 10 * weightKg + 6.25 * heightCm - 5 * age;
        return gender == Gender.MALE ? base + 5 : base - 161;
    }

    public static double tdee(double bmr, ActivityLevel level) {
        return bmr * level.getFactor();
    }

    /** 目标热量 = TDEE × 目标系数，且不低于安全下限（max(1200/1500, BMR)）。 */
    public static double targetKcal(Gender gender, double bmr, double tdee, Goal goal) {
        double raw = tdee * goal.getFactor();
        double floor = gender == Gender.MALE ? FLOOR_MALE : FLOOR_FEMALE;
        return Math.max(Math.max(raw, floor), bmr);
    }

    /** 宏量营养素克数：碳水 50% / 蛋白 25% / 脂肪 25%。 */
    public static Macros macros(double kcal) {
        double protein = kcal * PROTEIN_RATIO / 4;
        double fat = kcal * FAT_RATIO / 9;
        double carb = kcal * CARB_RATIO / 4;
        return new Macros(protein, fat, carb);
    }

    public static double mealKcal(double targetKcal, MealType meal) {
        return targetKcal * meal.getShare();
    }

    public record Macros(double proteinG, double fatG, double carbG) {
    }
}
