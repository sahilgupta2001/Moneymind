package com.moneymind.invoice.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.invoice.dto.InvoiceRequest;
import com.moneymind.invoice.dto.InvoiceResponse;
import com.moneymind.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(invoiceService.list(user.getId()));
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody InvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.create(user.getId(), request));
    }

    @PatchMapping("/{id}/paid")
    public ResponseEntity<InvoiceResponse> setPaid(
            @AuthenticationPrincipal User user, @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean paid) {
        return ResponseEntity.ok(invoiceService.setPaid(user.getId(), id, paid));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        invoiceService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
