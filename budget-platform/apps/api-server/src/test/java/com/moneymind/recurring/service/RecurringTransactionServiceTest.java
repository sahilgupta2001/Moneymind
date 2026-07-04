package com.moneymind.recurring.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.recurring.dto.RecurringTransactionRequest;
import com.moneymind.recurring.entity.RecurrenceFrequency;
import com.moneymind.recurring.entity.RecurringTransaction;
import com.moneymind.recurring.repository.RecurringTransactionRepository;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.service.TransactionService;
import com.moneymind.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for recurring-transaction generation: catch-up over missed periods, end-date
 * deactivation, schedule advancement, and create-time structural validation. Uses DAILY/WEEKLY
 * frequencies for deterministic day arithmetic (no month-length clamping).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecurringTransactionServiceTest {

    private static final long USER = 5L;
    private final LocalDate today = LocalDate.now();

    @Mock private RecurringTransactionRepository recurringRepository;
    @Mock private TransactionService transactionService;
    @Mock private WalletRepository walletRepository;
    @Mock private CategoryRepository categoryRepository;
    @InjectMocks private RecurringTransactionService service;

    @BeforeEach
    void saveReturnsArg() {
        lenient().when(recurringRepository.save(any(RecurringTransaction.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    private RecurringTransaction rule(RecurrenceFrequency freq, int interval, LocalDate nextRun, LocalDate endDate) {
        return RecurringTransaction.builder()
                .id(1L).userId(USER).type(TransactionType.EXPENSE).walletId(1L)
                .amount(new BigDecimal("10")).frequency(freq).intervalCount(interval)
                .startDate(nextRun).nextRunDate(nextRun).endDate(endDate).active(true).build();
    }

    private void stubDue(RecurringTransaction rt) {
        when(recurringRepository.findByUserIdAndActiveTrueAndNextRunDateLessThanEqual(eq(USER), any()))
                .thenReturn(List.of(rt));
    }

    @Test
    void catchUpGeneratesOnePerMissedPeriodAndAdvances() {
        RecurringTransaction rt = rule(RecurrenceFrequency.DAILY, 1, today.minusDays(3), null);
        stubDue(rt);

        int generated = service.processDue(USER);

        assertEquals(4, generated); // days -3, -2, -1, 0
        verify(transactionService, times(4)).create(eq(USER), any(TransactionRequest.class));
        assertEquals(today.plusDays(1), rt.getNextRunDate());
        assertTrue(rt.isActive());
    }

    @Test
    void generationStopsAtEndDateAndDeactivates() {
        RecurringTransaction rt = rule(RecurrenceFrequency.DAILY, 1, today.minusDays(5), today.minusDays(3));
        stubDue(rt);

        int generated = service.processDue(USER);

        assertEquals(3, generated); // days -5, -4, -3 (within end date); -2 would exceed it
        assertFalse(rt.isActive());
        verify(transactionService, times(3)).create(eq(USER), any(TransactionRequest.class));
    }

    @Test
    void weeklyIntervalAdvancesByIntervalTimesSevenDays() {
        RecurringTransaction rt = rule(RecurrenceFrequency.WEEKLY, 2, today, null);
        stubDue(rt);

        int generated = service.processDue(USER);

        assertEquals(1, generated);
        assertEquals(today.plusDays(14), rt.getNextRunDate());
    }

    @Test
    void createRejectsTransferWithCategory() {
        var req = new RecurringTransactionRequest(TransactionType.TRANSFER, 1L, 2L, 5L,
                new BigDecimal("10"), null, RecurrenceFrequency.MONTHLY, 1, today, null);
        assertThrows(BusinessException.class, () -> service.create(USER, req));
    }

    @Test
    void createRejectsExpenseWithDestinationWallet() {
        var req = new RecurringTransactionRequest(TransactionType.EXPENSE, 1L, 2L, null,
                new BigDecimal("10"), null, RecurrenceFrequency.MONTHLY, 1, today, null);
        assertThrows(BusinessException.class, () -> service.create(USER, req));
    }

    @Test
    void createRejectsEndDateBeforeStart() {
        var req = new RecurringTransactionRequest(TransactionType.EXPENSE, 1L, null, null,
                new BigDecimal("10"), null, RecurrenceFrequency.MONTHLY, 1, today, today.minusDays(1));
        assertThrows(BusinessException.class, () -> service.create(USER, req));
    }
}
