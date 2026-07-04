package com.moneymind.profile.controller;

import com.moneymind.auth.dto.AuthResponse;
import com.moneymind.auth.entity.User;
import com.moneymind.profile.dto.PasswordChangeRequest;
import com.moneymind.profile.dto.ProfileRequest;
import com.moneymind.profile.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @PatchMapping
    public ResponseEntity<AuthResponse.UserInfo> update(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.ok(profileService.update(user, request));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PasswordChangeRequest request) {
        profileService.changePassword(user, request);
        return ResponseEntity.noContent().build();
    }
}
