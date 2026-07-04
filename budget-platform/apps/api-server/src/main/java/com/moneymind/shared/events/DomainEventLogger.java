package com.moneymind.shared.events;

import com.moneymind.budget.event.BudgetExceededEvent;
import com.moneymind.goal.event.GoalAchievedEvent;
import com.moneymind.transaction.event.TransactionCreatedEvent;
import com.moneymind.transaction.event.TransactionUpdatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DomainEventLogger {

    @EventListener
    public void on(TransactionCreatedEvent e) {
        log.info("[EVENT] {} | user={} tx={} type={} amount={} wallet={}",
                e.eventType(), e.userId(), e.transactionId(), e.type(), e.amount(), e.walletId());
    }

    @EventListener
    public void on(TransactionUpdatedEvent e) {
        log.info("[EVENT] {} | user={} tx={} type={} amount={} wallet={}",
                e.eventType(), e.userId(), e.transactionId(), e.type(), e.amount(), e.walletId());
    }

    @EventListener
    public void on(BudgetExceededEvent e) {
        log.info("[EVENT] {} | user={} budget={} category='{}' spent={} limit={}",
                e.eventType(), e.userId(), e.budgetId(), e.categoryName(), e.spent(), e.limit());
    }

    @EventListener
    public void on(GoalAchievedEvent e) {
        log.info("[EVENT] {} | user={} goal={} name='{}' target={}",
                e.eventType(), e.userId(), e.goalId(), e.goalName(), e.targetAmount());
    }
}
