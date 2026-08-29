package com.nutri.app.report;

import com.nutri.app.common.ApiException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReportPeriod {

    WEEK("week", "最近 7 天"),
    MONTH("month", "本月"),
    YEAR("year", "今年");

    private final String code;
    private final String label;

    public static ReportPeriod of(String code) {
        for (ReportPeriod p : values()) {
            if (p.code.equalsIgnoreCase(code)) {
                return p;
            }
        }
        throw ApiException.badRequest("不支持的报告周期: " + code + "（可选 week/month/year）");
    }
}
