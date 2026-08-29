package com.nutri.app.meallog;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/logs")
@RequiredArgsConstructor
@Validated
public class LogController {

    private final LogService logService;

    @Data
    public static class CheckinReq {
        /** 不传默认今天（补记时传） */
        private LocalDate date;
        @NotNull(message = "餐次不能为空")
        @Min(value = 1, message = "餐次不合法")
        @Max(value = 3, message = "餐次不合法")
        private Integer mealType;
        @NotNull(message = "recipeId 不能为空")
        private Long recipeId;
        /** 千分比整数：500=半份 1000=标准份 1500=1.5份 2000=双份 */
        @Min(value = 100, message = "分量不合法")
        @Max(value = 2500, message = "分量不合法")
        private Integer portionPermille = 1000;
    }

    @PostMapping("/meal")
    public ApiResponse<MealLogEntity> checkin(@Validated @RequestBody CheckinReq req) {
        return ApiResponse.ok(logService.checkin(UserContext.get(), req));
    }

    @GetMapping("/day")
    public ApiResponse<List<MealLogEntity>> day(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.ok(logService.dayLogs(UserContext.get(), date));
    }
}
