package com.moneymind.category.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.category.dto.CategoryRequest;
import com.moneymind.category.dto.CategoryResponse;
import com.moneymind.category.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(categoryService.list(user.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> get(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(categoryService.get(user.getId(), id));
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(
            @AuthenticationPrincipal User user, @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> update(
            @AuthenticationPrincipal User user, @PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(categoryService.update(user.getId(), id, request));
    }

    @PatchMapping("/{id}/archive")
    public ResponseEntity<CategoryResponse> archive(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(categoryService.setArchived(user.getId(), id, true));
    }

    @PatchMapping("/{id}/unarchive")
    public ResponseEntity<CategoryResponse> unarchive(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return ResponseEntity.ok(categoryService.setArchived(user.getId(), id, false));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        categoryService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
