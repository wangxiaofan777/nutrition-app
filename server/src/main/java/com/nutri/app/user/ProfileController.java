package com.nutri.app.user;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import com.nutri.app.recommend.NutrientMath;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Validated
public class ProfileController {

    private final ProfileService profileService;

    @Data
    public static class SaveReq {
        @NotNull(message = "性别不能为空")
        @Min(value = 1, message = "性别不合法")
        @Max(value = 2, message = "性别不合法")
        private Integer gender;
        @NotNull(message = "出生年不能为空")
        private Integer birthYear;
        @NotNull(message = "身高不能为空")
        @Min(value = 100, message = "身高不合法")
        @Max(value = 250, message = "身高不合法")
        private Double heightCm;
        @NotNull(message = "体重不能为空")
        @Min(value = 30, message = "体重不合法")
        @Max(value = 300, message = "体重不合法")
        private Double weightKg;
        @NotNull(message = "活动量不能为空")
        @Min(value = 1, message = "活动量不合法")
        @Max(value = 4, message = "活动量不合法")
        private Integer activityLevel;
        @NotNull(message = "目标不能为空")
        @Min(value = 1, message = "目标不合法")
        @Max(value = 3, message = "目标不合法")
        private Integer goal;
    }

    @Data
    public static class ProfileResp {
        private Integer gender;
        private Integer birthYear;
        private Double heightCm;
        private Double weightKg;
        private Integer activityLevel;
        private Integer goal;
        private Double bmr;
        private Double tdee;
        private Double targetKcal;
        private Double proteinG;
        private Double fatG;
        private Double carbG;
    }

    @GetMapping
    public ApiResponse<ProfileResp> get() {
        return ApiResponse.ok(profileService.respOf(UserContext.get()).orElse(null));
    }

    @GetMapping("/targets")
    public ApiResponse<ProfileResp> targets() {
        return get();
    }

    @PutMapping
    public ApiResponse<ProfileResp> save(@Validated @RequestBody SaveReq req) {
        return ApiResponse.ok(profileService.save(UserContext.get(), req));
    }
}
