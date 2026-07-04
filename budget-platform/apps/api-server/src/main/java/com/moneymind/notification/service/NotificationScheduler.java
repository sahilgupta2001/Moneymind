package com.moneymind.notification.service;

import com.moneymind.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final UserRepository userRepository;
    private final NotificationService notificationService;

    /** Runs notification refresh for every user once per hour. */
    @Scheduled(fixedDelay = 3_600_000)
    public void refreshAll() {
        userRepository.findAll().forEach(user -> {
            try {
                notificationService.refresh(user.getId());
            } catch (Exception e) {
                log.warn("Notification refresh failed for user {}: {}", user.getId(), e.getMessage());
            }
        });
    }
}
