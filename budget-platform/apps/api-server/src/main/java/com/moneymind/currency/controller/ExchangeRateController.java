package com.moneymind.currency.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.currency.dto.ExchangeRateRequest;
import com.moneymind.currency.dto.ExchangeRateResponse;
import com.moneymind.currency.service.ExchangeRateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/exchange-rates")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    @GetMapping
    public ResponseEntity<List<ExchangeRateResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(exchangeRateService.list(user.getId()));
    }

    /** Creates a new rate or overwrites the existing one for the same currency pair. */
    @PutMapping
    public ResponseEntity<ExchangeRateResponse> upsert(
            @AuthenticationPrincipal User user, @Valid @RequestBody ExchangeRateRequest request) {
        return ResponseEntity.ok(exchangeRateService.upsert(user.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        exchangeRateService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
