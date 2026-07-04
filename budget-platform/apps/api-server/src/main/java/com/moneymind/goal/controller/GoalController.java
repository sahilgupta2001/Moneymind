package com.moneymind.goal.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.goal.dto.ContributionRequest;
import com.moneymind.goal.dto.GoalRequest;
import com.moneymind.goal.dto.GoalResponse;
import com.moneymind.goal.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public ResponseEntity<List<GoalResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(goalService.list(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GoalResponse> get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(goalService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<GoalResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(goalService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GoalResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(goalService.update(user.getId(), id, request));
    }

    @PatchMapping("/{id}/contribute")
    public ResponseEntity<GoalResponse> contribute(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody ContributionRequest request) {
        return ResponseEntity.ok(goalService.contribute(user.getId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        goalService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
