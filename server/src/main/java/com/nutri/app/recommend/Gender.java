package com.nutri.app.recommend;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Gender {

    MALE(1, "男"),
    FEMALE(2, "女");

    private final int code;
    private final String label;

    public static Gender of(int code) {
        for (Gender g : values()) {
            if (g.code == code) {
                return g;
            }
        }
        throw new IllegalArgumentException("未知性别: " + code);
    }
}
