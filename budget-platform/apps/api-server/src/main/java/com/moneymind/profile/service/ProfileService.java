package com.moneymind.profile.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.auth.dto.AuthResponse;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.profile.dto.PasswordChangeRequest;
import com.moneymind.profile.dto.ProfileRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse.UserInfo update(User principal, ProfileRequest request) {
        String newEmail = request.email().trim().toLowerCase();
        boolean emailChanged = !principal.getEmail().equalsIgnoreCase(newEmail);
        if (emailChanged && userRepository.existsByEmail(newEmail)) {
            throw new BusinessException("Email already in use", HttpStatus.CONFLICT);
        }
        principal.setName(request.name().trim());
        principal.setEmail(newEmail);
        principal.setBaseCurrency(request.baseCurrency().trim().toUpperCase());
        if (emailChanged) {
            // JWT subject is the email; changing it invalidates existing tokens — bump version
            // so the frontend gets a 401 and redirects to login with a clear reason.
            principal.setTokenVersion(principal.getTokenVersion() + 1);
        }
        User saved = userRepository.save(principal);
        return new AuthResponse.UserInfo(saved.getId(), saved.getEmail(), saved.getName(), saved.getRole(), saved.getBaseCurrency());
    }

    @Transactional
    public void changePassword(User principal, PasswordChangeRequest request) {
        if (!passwordEncoder.matches(request.currentPassword(), principal.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect", HttpStatus.BAD_REQUEST);
        }
        principal.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        // Bump token version to invalidate all existing sessions after a password change
        principal.setTokenVersion(principal.getTokenVersion() + 1);
        userRepository.save(principal);
    }
}
