package com.nutri.app.plan;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plan")
@RequiredArgsConstructor
@Validated
public class PlanController {

    private final PlanService planService;

    @Data
    public static class SwapReq {
        @NotNull(message = "planMealId 不能为空")
        private Long planMealId;
        @NotNull(message = "recipeId 不能为空")
        private Long recipeId;
    }

    @GetMapping("/today")
    public ApiResponse<PlanService.DayPlanResp> today(
            @RequestParam(required = false, defaultValue = "false") boolean force) {
        return ApiResponse.ok(planService.todayPlan(UserContext.get(), force));
    }

    @PostMapping("/swap")
    public ApiResponse<PlanService.MealResp> swap(@Validated @RequestBody SwapReq req) {
        return ApiResponse.ok(planService.swap(UserContext.get(), req.getPlanMealId(), req.getRecipeId()));
    }
}
