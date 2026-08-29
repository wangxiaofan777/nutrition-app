package com.nutri.app.report;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    /** period：week / month / year */
    @GetMapping("/{period}")
    public ApiResponse<ReportService.ReportResp> report(@PathVariable String period) {
        return ApiResponse.ok(reportService.report(UserContext.get(), ReportPeriod.of(period)));
    }
}
