package com.nutri.app.recommend;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ActivityLevel {

    SEDENTARY(1, "久坐（几乎不动）", 1.2),
    LIGHT(2, "轻度活动（每周运动 1-3 次）", 1.375),
    MODERATE(3, "中度活动（每周运动 3-5 次）", 1.55),
    ACTIVE(4, "高强度（每周运动 6-7 次）", 1.725);

    private final int code;
    private final String label;
    private final double factor;

    public static ActivityLevel of(int code) {
        for (ActivityLevel a : values()) {
            if (a.code == code) {
                return a;
            }
        }
        throw new IllegalArgumentException("未知活动量: " + code);
    }
}
