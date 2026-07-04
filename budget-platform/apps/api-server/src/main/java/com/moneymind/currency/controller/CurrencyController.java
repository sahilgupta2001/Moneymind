package com.moneymind.currency.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.currency.dto.NetWorthResponse;
import com.moneymind.currency.service.CurrencyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/currency")
@RequiredArgsConstructor
public class CurrencyController {

    private final CurrencyService currencyService;

    @GetMapping("/net-worth")
    public ResponseEntity<NetWorthResponse> netWorth(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(currencyService.netWorth(user.getId()));
    }
}
