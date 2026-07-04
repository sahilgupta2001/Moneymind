package com.moneymind.gst2b.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.gst2b.dto.Gst2bRequest;
import com.moneymind.gst2b.dto.Gst2bResponse;
import com.moneymind.gst2b.dto.Gst2bSummaryResponse;
import com.moneymind.gst2b.service.Gst2bService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gst2b")
@RequiredArgsConstructor
public class Gst2bController {

    private final Gst2bService service;

    @GetMapping
    public ResponseEntity<Gst2bSummaryResponse> summary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.summary(user.getId()));
    }

    @PostMapping
    public ResponseEntity<Gst2bResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody Gst2bRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(user.getId(), request));
    }

    @PatchMapping("/{id}/match")
    public ResponseEntity<Gst2bResponse> setMatched(
            @AuthenticationPrincipal User user, @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean matched) {
        return ResponseEntity.ok(service.setMatched(user.getId(), id, matched));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        service.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
