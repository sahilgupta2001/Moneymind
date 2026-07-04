package com.moneymind.asset.controller;

import com.moneymind.asset.dto.FixedAssetRequest;
import com.moneymind.asset.dto.FixedAssetResponse;
import com.moneymind.asset.service.FixedAssetService;
import com.moneymind.auth.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/assets")
@RequiredArgsConstructor
public class FixedAssetController {

    private final FixedAssetService assetService;

    @GetMapping
    public ResponseEntity<List<FixedAssetResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(assetService.list(user.getId()));
    }

    @PostMapping
    public ResponseEntity<FixedAssetResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody FixedAssetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.create(user.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        assetService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
