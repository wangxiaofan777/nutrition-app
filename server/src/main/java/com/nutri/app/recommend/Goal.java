package com.nutri.app.recommend;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Goal {

    CUT(1, "减脂", 0.8),
    BULK(2, "增肌", 1.1),
    MAINTAIN(3, "维持", 1.0);

    private final int code;
    private final String label;
    private final double factor;

    public static Goal of(int code) {
        for (Goal g : values()) {
            if (g.code == code) {
                return g;
            }
        }
        throw new IllegalArgumentException("未知目标: " + code);
    }
}
