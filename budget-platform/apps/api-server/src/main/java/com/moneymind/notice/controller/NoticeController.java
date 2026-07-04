package com.moneymind.notice.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.notice.dto.NoticeRequest;
import com.moneymind.notice.dto.NoticeResponse;
import com.moneymind.notice.dto.NoticeSummaryResponse;
import com.moneymind.notice.entity.NoticeStatus;
import com.moneymind.notice.service.NoticeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService service;

    @GetMapping
    public ResponseEntity<NoticeSummaryResponse> summary(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.summary(user.getId()));
    }

    @PostMapping
    public ResponseEntity<NoticeResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody NoticeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(user.getId(), request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<NoticeResponse> setStatus(
            @AuthenticationPrincipal User user, @PathVariable Long id, @RequestParam NoticeStatus status) {
        return ResponseEntity.ok(service.setStatus(user.getId(), id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        service.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
