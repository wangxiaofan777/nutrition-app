package com.nutri.app.recommend;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MealType {

    COMMON(0, "通用", 0),
    BREAKFAST(1, "早餐", 0.3),
    LUNCH(2, "午餐", 0.4),
    DINNER(3, "晚餐", 0.3);

    private final int code;
    private final String label;
    /** 该餐分摊的每日目标热量比例 */
    private final double share;

    public static MealType of(int code) {
        for (MealType m : values()) {
            if (m.code == code) {
                return m;
            }
        }
        throw new IllegalArgumentException("未知餐次: " + code);
    }
}
