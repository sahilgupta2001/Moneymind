package com.moneymind.compliance.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.compliance.dto.ComplianceDueItem;
import com.moneymind.compliance.service.ComplianceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/compliance")
@RequiredArgsConstructor
public class ComplianceController {

    private final ComplianceService complianceService;

    /** Upcoming statutory due dates within the next {@code days} days (default 120). */
    @GetMapping("/calendar")
    public ResponseEntity<List<ComplianceDueItem>> calendar(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false, defaultValue = "120") int days) {
        return ResponseEntity.ok(complianceService.upcoming(days));
    }
}
