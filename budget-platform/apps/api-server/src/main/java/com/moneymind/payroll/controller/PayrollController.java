package com.moneymind.payroll.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.payroll.dto.EmployeeRequest;
import com.moneymind.payroll.dto.PayrollRegisterResponse;
import com.moneymind.payroll.dto.PayslipResponse;
import com.moneymind.payroll.service.PayrollService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    @GetMapping("/register")
    public ResponseEntity<PayrollRegisterResponse> register(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(payrollService.register(user.getId()));
    }

    @PostMapping("/employees")
    public ResponseEntity<PayslipResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.create(user.getId(), request));
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        payrollService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
