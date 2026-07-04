package com.moneymind.analytics.controller;

import com.moneymind.analytics.dto.CategoryBreakdownResponse;
import com.moneymind.analytics.dto.SummaryResponse;
import com.moneymind.analytics.dto.TrendPointResponse;
import com.moneymind.analytics.service.AnalyticsService;
import com.moneymind.auth.entity.User;
import com.moneymind.transaction.entity.TransactionType;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<SummaryResponse> summary(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        return ResponseEntity.ok(analyticsService.summary(user.getId(), range[0], range[1]));
    }

    @GetMapping("/by-category")
    public ResponseEntity<List<CategoryBreakdownResponse>> byCategory(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "EXPENSE") TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        return ResponseEntity.ok(analyticsService.byCategory(user.getId(), type, range[0], range[1]));
    }

    @GetMapping("/trend")
    public ResponseEntity<List<TrendPointResponse>> trend(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "6") int months) {
        int clamped = Math.min(Math.max(months, 1), 24);
        return ResponseEntity.ok(analyticsService.trend(user.getId(), clamped));
    }

    /** Defaults a missing range to the current calendar month. */
    private static LocalDate[] defaultRange(LocalDate from, LocalDate to) {
        YearMonth now = YearMonth.now();
        return new LocalDate[]{
                from != null ? from : now.atDay(1),
                to != null ? to : now.atEndOfMonth()
        };
    }
}
