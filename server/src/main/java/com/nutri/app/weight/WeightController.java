package com.nutri.app.weight;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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
@RequestMapping("/api/v1/weight")
@RequiredArgsConstructor
@Validated
public class WeightController {

    private final WeightService weightService;

    @Data
    public static class SaveReq {
        @NotNull(message = "体重不能为空")
        @DecimalMin(value = "30", message = "体重不合法")
        @DecimalMax(value = "300", message = "体重不合法")
        private Double weightKg;
        /** 不传默认今天 */
        private LocalDate date;
    }

    @PostMapping
    public ApiResponse<WeightLogEntity> save(@Validated @RequestBody SaveReq req) {
        LocalDate date = req.getDate() == null ? LocalDate.now() : req.getDate();
        return ApiResponse.ok(weightService.upsert(UserContext.get(), req.getWeightKg(), date));
    }

    @GetMapping("/list")
    public ApiResponse<List<WeightLogEntity>> list(
            @RequestParam(required = false, defaultValue = "90") int limit) {
        return ApiResponse.ok(weightService.list(UserContext.get(), limit));
    }
}
