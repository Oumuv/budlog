package dev.oumuv.budlog.dashboard;

import dev.oumuv.budlog.common.ApiResponse;
import dev.oumuv.budlog.summary.SummaryService;
import dev.oumuv.budlog.summary.TrendDay;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService service;

    private final SummaryService summary;

    public DashboardController(DashboardService service, SummaryService summary) {
        this.service = service;
        this.summary = summary;
    }

    @GetMapping("/trends")
    public ApiResponse<List<TrendDay>> trends(@RequestParam int days) {
        return ApiResponse.success(summary.trends(days));
    }

    @GetMapping
    public ApiResponse<DashboardResponse> get(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.success(service.get(date));
    }
}
