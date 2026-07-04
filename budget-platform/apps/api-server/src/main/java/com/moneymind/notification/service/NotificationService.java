package com.moneymind.notification.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.budget.dto.BudgetResponse;
import com.moneymind.budget.event.BudgetExceededEvent;
import com.moneymind.budget.service.BudgetService;
import com.moneymind.compliance.dto.ComplianceDueItem;
import com.moneymind.compliance.service.ComplianceService;
import com.moneymind.goal.dto.GoalResponse;
import com.moneymind.goal.service.GoalService;
import com.moneymind.notification.dto.NotificationResponse;
import com.moneymind.notification.entity.Notification;
import com.moneymind.notification.entity.NotificationType;
import com.moneymind.notification.repository.NotificationRepository;
import com.moneymind.shared.events.EventPublisher;
import com.moneymind.wallet.dto.WalletResponse;
import com.moneymind.wallet.entity.WalletType;
import com.moneymind.wallet.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    /** A budget at or above this fraction of its limit (but not yet over) triggers a warning. */
    private static final BigDecimal WARNING_FRACTION = new BigDecimal("0.80");
    /** Non-card wallets below this balance trigger a low-balance alert. */
    private static final BigDecimal LOW_BALANCE_THRESHOLD = new BigDecimal("100");
    /** Statutory due dates within this many days raise a compliance reminder. */
    private static final int COMPLIANCE_REMINDER_DAYS = 7;

    private final NotificationRepository notificationRepository;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final WalletService walletService;
    private final ComplianceService complianceService;
    private final EventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(Long userId, boolean unreadOnly) {
        List<Notification> rows = unreadOnly
                ? notificationRepository.findByUserIdAndReadFlagFalseOrderByCreatedAtDesc(userId)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return rows.stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFlagFalse(userId);
    }

    /** Evaluates the current budget/goal/wallet state and creates or upgrades alerts (deduped). */
    @Transactional
    public List<NotificationResponse> refresh(Long userId) {
        for (BudgetResponse b : budgetService.list(userId)) {
            String key = "budget:" + b.id() + ":" + b.periodStart();
            if (b.spent().compareTo(b.amount()) >= 0) {
                upsert(userId, NotificationType.BUDGET_EXCEEDED, key,
                        "Budget exceeded: " + b.categoryName(),
                        "You've spent " + plain(b.spent()) + " of your " + plain(b.amount())
                                + " " + periodWord(b) + " budget for " + b.categoryName() + ".");
                eventPublisher.publish(BudgetExceededEvent.of(
                        userId, b.id(), b.categoryId(), b.categoryName(), b.spent(), b.amount()));
            } else if (isWarning(b)) {
                upsert(userId, NotificationType.BUDGET_WARNING, key,
                        "Budget alert: " + b.categoryName(),
                        "You've used most of your " + periodWord(b) + " " + b.categoryName()
                                + " budget — " + plain(b.spent()) + " of " + plain(b.amount()) + ".");
            }
        }

        for (GoalResponse g : goalService.list(userId)) {
            if (g.achieved()) {
                upsert(userId, NotificationType.GOAL_ACHIEVED, "goal:" + g.id(),
                        "Goal achieved: " + g.name(),
                        "You've reached your savings target of " + plain(g.targetAmount())
                                + " for " + g.name() + ". Nicely done!");
            }
        }

        for (WalletResponse w : walletService.list(userId)) {
            if (!w.archived() && w.type() != WalletType.CARD
                    && w.balance().compareTo(LOW_BALANCE_THRESHOLD) < 0) {
                upsert(userId, NotificationType.LOW_BALANCE, "wallet:" + w.id(),
                        "Low balance: " + w.name(),
                        w.name() + " is running low — " + plain(w.balance()) + " remaining.");
            }
        }

        for (ComplianceDueItem c : complianceService.upcoming(COMPLIANCE_REMINDER_DAYS)) {
            String when = c.daysUntil() == 0 ? "today"
                    : c.daysUntil() == 1 ? "tomorrow"
                    : "in " + c.daysUntil() + " days";
            upsert(userId, NotificationType.COMPLIANCE_DUE, "compliance:" + c.key() + ":" + c.dueDate(),
                    "Filing due " + when + ": " + c.title(),
                    c.title() + " (" + c.category() + ") is due on " + c.dueDate() + ".");
        }

        return list(userId, false);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification n = findOwned(userId, id);
        n.setReadFlag(true);
        return NotificationResponse.from(notificationRepository.save(n));
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        notificationRepository.delete(findOwned(userId, id));
    }

    /**
     * Creates the notification if its dedupe key is new. If one already exists but the severity
     * changed (e.g. warning → exceeded), updates it and re-flags it unread; otherwise leaves it.
     */
    private void upsert(Long userId, NotificationType type, String dedupeKey, String title, String message) {
        Optional<Notification> existing = notificationRepository.findByUserIdAndDedupeKey(userId, dedupeKey);
        if (existing.isPresent()) {
            Notification n = existing.get();
            if (n.getType() != type) {
                n.setType(type);
                n.setTitle(title);
                n.setMessage(message);
                n.setReadFlag(false);
                notificationRepository.save(n);
            }
        } else {
            notificationRepository.save(Notification.builder()
                    .userId(userId)
                    .type(type)
                    .title(title)
                    .message(message)
                    .dedupeKey(dedupeKey)
                    .readFlag(false)
                    .build());
        }
    }

    private boolean isWarning(BudgetResponse b) {
        if (b.amount().signum() <= 0) {
            return false;
        }
        // spent / amount >= 0.80  ⇔  spent >= amount * 0.80
        return b.spent().compareTo(b.amount().multiply(WARNING_FRACTION)) >= 0;
    }

    private Notification findOwned(Long userId, Long id) {
        return notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
    }

    private static String periodWord(BudgetResponse b) {
        return b.period().name().toLowerCase();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
