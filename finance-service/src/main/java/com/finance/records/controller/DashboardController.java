package com.finance.records.controller;

import com.finance.records.dto.ApiResponse;
import com.finance.records.dto.DashboardSummary;
import com.finance.records.dto.MonthlyTrend;
import com.finance.records.security.UserPrincipal;
import com.finance.records.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * High-level summary: totals, category breakdowns, recent transactions.
     * Roles: VIEWER, ANALYST, ADMIN
     */
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummary>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getSummary()));
    }

    /**
     * Monthly income vs expenses trend.
     * Roles: ANALYST, ADMIN
     *
     * @param months how many months back to include (default 12)
     */
    @GetMapping("/trends/monthly")
    public ResponseEntity<ApiResponse<List<MonthlyTrend>>> getMonthlyTrends(
            @RequestParam(defaultValue = "12") int months,
            @AuthenticationPrincipal UserPrincipal caller) {
        requireAnalystOrAbove(caller);
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getMonthlyTrends(months)));
    }

    /**
     * Per-category income and expense totals.
     * Roles: VIEWER, ANALYST, ADMIN
     */
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<Map<String, List<DashboardSummary.CategorySummary>>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getCategoryBreakdown()));
    }

    // ------------------------------------------------------------------
    // Access control helpers
    // ------------------------------------------------------------------

    private void requireAnalystOrAbove(UserPrincipal caller) {
        if (caller == null || caller.isViewer()) {
            throw new AccessDeniedException("ANALYST or ADMIN role required for trend data");
        }
    }
}
