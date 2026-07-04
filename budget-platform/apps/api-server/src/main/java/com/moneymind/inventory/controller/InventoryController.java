package com.moneymind.inventory.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.inventory.dto.InventorySummaryResponse;
import com.moneymind.inventory.dto.StockItemRequest;
import com.moneymind.inventory.dto.StockItemResponse;
import com.moneymind.inventory.dto.StockMovementRequest;
import com.moneymind.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService service;

    @GetMapping
    public ResponseEntity<InventorySummaryResponse> summary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.summary(user.getId()));
    }

    @PostMapping
    public ResponseEntity<StockItemResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody StockItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(user.getId(), request));
    }

    @PostMapping("/{id}/movement")
    public ResponseEntity<StockItemResponse> move(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody StockMovementRequest request) {
        return ResponseEntity.ok(service.move(user.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        service.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
