package com.moneymind.goal.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.goal.dto.ContributionRequest;
import com.moneymind.goal.dto.GoalRequest;
import com.moneymind.goal.dto.GoalResponse;
import com.moneymind.goal.entity.Goal;
import com.moneymind.goal.event.GoalAchievedEvent;
import com.moneymind.goal.repository.GoalRepository;
import com.moneymind.shared.events.EventPublisher;
import com.moneymind.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalRepository goalRepository;
    private final WalletService walletService;
    private final EventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<GoalResponse> list(Long userId) {
        return goalRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse get(Long userId, Long id) {
        return toResponse(findOwned(userId, id));
    }

    @Transactional
    public GoalResponse create(Long userId, GoalRequest request) {
        Goal goal = Goal.builder()
                .userId(userId)
                .name(request.name().trim())
                .targetAmount(request.targetAmount())
                .currentAmount(BigDecimal.ZERO)
                .targetDate(request.targetDate())
                .build();
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse update(Long userId, Long id, GoalRequest request) {
        Goal goal = findOwned(userId, id);
        goal.setName(request.name().trim());
        goal.setTargetAmount(request.targetAmount());
        goal.setTargetDate(request.targetDate());
        return toResponse(goalRepository.save(goal));
    }

    /** Adds {@code amount} to the goal's saved balance (negative withdraws); result is clamped at zero.
     *  If a walletId is supplied, the wallet balance is adjusted by the *actual* delta after clamping
     *  (so a withdrawal can never credit more than was actually in the goal). */
    @Transactional
    public GoalResponse contribute(Long userId, Long id, ContributionRequest request) {
        Goal goal = findOwned(userId, id);
        BigDecimal previous = goal.getCurrentAmount();
        BigDecimal updated = previous.add(request.amount());
        if (updated.signum() < 0) {
            updated = BigDecimal.ZERO;
        }
        boolean wasAchieved = previous.compareTo(goal.getTargetAmount()) >= 0;
        goal.setCurrentAmount(updated);
        if (request.walletId() != null) {
            // Use actual delta (post-clamp), not the raw request amount
            BigDecimal actualDelta = updated.subtract(previous);
            walletService.adjustBalance(userId, request.walletId(), actualDelta.negate());
        }
        Goal saved = goalRepository.save(goal);
        boolean nowAchieved = updated.compareTo(saved.getTargetAmount()) >= 0;
        if (!wasAchieved && nowAchieved) {
            eventPublisher.publish(GoalAchievedEvent.of(userId, saved.getId(), saved.getName(), saved.getTargetAmount()));
        }
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        goalRepository.delete(findOwned(userId, id));
    }

    private Goal findOwned(Long userId, Long id) {
        return goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal", id));
    }

    private GoalResponse toResponse(Goal goal) {
        BigDecimal remaining = goal.getTargetAmount().subtract(goal.getCurrentAmount());
        boolean achieved = remaining.signum() <= 0;
        if (remaining.signum() < 0) {
            remaining = BigDecimal.ZERO;
        }
        return new GoalResponse(
                goal.getId(),
                goal.getName(),
                goal.getTargetAmount(),
                goal.getCurrentAmount(),
                remaining,
                achieved,
                goal.getTargetDate(),
                goal.getCreatedAt(),
                goal.getUpdatedAt()
        );
    }
}
