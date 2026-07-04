package com.moneymind.recurring.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Generates due recurring transactions once a day. */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecurringTransactionScheduler {

    private final RecurringTransactionService recurringService;

    /** Runs daily at 01:00 server time; catches up any occurrences missed while down. */
    @Scheduled(cron = "0 0 1 * * *")
    public void generateDue() {
        int generated = recurringService.processAllDue();
        if (generated > 0) {
            log.info("Recurring transactions generated: {}", generated);
        }
    }
}
