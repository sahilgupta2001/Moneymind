package com.moneymind.transaction.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.document.service.DocumentService;
import com.moneymind.shared.events.EventPublisher;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.repository.TransactionRepository;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the money-path: how transactions mutate wallet balances. This is the riskiest
 * logic in the app (a sign error here means wrong balances), so it's covered directly with
 * mocked repositories — no DB needed. Wallets returned by the mock are the same instances the
 * service mutates, so we can assert their balances after each operation.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // name-map lookups are incidental to these assertions
class TransactionServiceTest {

    private static final long USER = 7L;

    @Mock private TransactionRepository transactionRepository;
    @Mock private WalletRepository walletRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private DocumentService documentService;
    @Mock private EventPublisher eventPublisher;
    @Mock private ExchangeRateService exchangeRateService;

    @InjectMocks private TransactionService service;

    private Wallet wallet(long id, String currency, String balance) {
        Wallet w = Wallet.builder()
                .id(id).userId(USER).name("W" + id).currency(currency)
                .balance(new BigDecimal(balance)).build();
        when(walletRepository.findByIdAndUserId(id, USER)).thenReturn(Optional.of(w));
        return w;
    }

    private void assertBalance(String expected, Wallet w) {
        assertEquals(0, new BigDecimal(expected).compareTo(w.getBalance()),
                () -> "expected " + expected + " but was " + w.getBalance());
    }

    private TransactionRequest req(TransactionType type, Long walletId, Long toWalletId,
                                   Long categoryId, String amount) {
        return new TransactionRequest(type, walletId, toWalletId, categoryId,
                new BigDecimal(amount), "test", LocalDate.now(),
                null, null, null, null, null);
    }

    @Test
    void incomeIncreasesWalletBalance() {
        Wallet w = wallet(1, "USD", "100.00");
        service.create(USER, req(TransactionType.INCOME, 1L, null, null, "50.00"));
        assertBalance("150.00", w);
        verify(transactionRepository).save(any(Transaction.class));
        verify(eventPublisher).publish(any());
    }

    @Test
    void expenseDecreasesWalletBalance() {
        Wallet w = wallet(1, "USD", "100.00");
        service.create(USER, req(TransactionType.EXPENSE, 1L, null, null, "30.00"));
        assertBalance("70.00", w);
    }

    @Test
    void sameCurrencyTransferMovesFullAmount() {
        Wallet src = wallet(1, "USD", "100.00");
        Wallet dst = wallet(2, "USD", "20.00");
        service.create(USER, req(TransactionType.TRANSFER, 1L, 2L, null, "40.00"));
        assertBalance("60.00", src);
        assertBalance("60.00", dst);
    }

    @Test
    void crossCurrencyTransferCreditsConvertedAmount() {
        Wallet src = wallet(1, "USD", "100.00");
        Wallet dst = wallet(2, "EUR", "0.00");
        when(exchangeRateService.convert(USER, new BigDecimal("40.00"), "USD", "EUR"))
                .thenReturn(new BigDecimal("36.80"));
        service.create(USER, req(TransactionType.TRANSFER, 1L, 2L, null, "40.00"));
        assertBalance("60.00", src);              // debited in source currency
        assertBalance("36.80", dst);              // credited the converted amount
    }

    @Test
    void updatingAmountAppliesOnlyTheNetDelta() {
        Transaction existing = Transaction.builder()
                .id(9L).userId(USER).type(TransactionType.INCOME).walletId(1L)
                .amount(new BigDecimal("50.00")).occurredOn(LocalDate.now()).build();
        when(transactionRepository.findByIdAndUserId(9L, USER)).thenReturn(Optional.of(existing));
        Wallet w = wallet(1, "USD", "150.00"); // balance already reflects the original +50

        service.update(USER, 9L, req(TransactionType.INCOME, 1L, null, null, "80.00"));

        assertBalance("180.00", w); // reverse 50, apply 80 => +30
    }

    @Test
    void changingTypeFromIncomeToExpenseReversesAndReapplies() {
        Transaction existing = Transaction.builder()
                .id(9L).userId(USER).type(TransactionType.INCOME).walletId(1L)
                .amount(new BigDecimal("50.00")).occurredOn(LocalDate.now()).build();
        when(transactionRepository.findByIdAndUserId(9L, USER)).thenReturn(Optional.of(existing));
        Wallet w = wallet(1, "USD", "150.00"); // includes original +50

        service.update(USER, 9L, req(TransactionType.EXPENSE, 1L, null, null, "50.00"));

        assertBalance("50.00", w); // reverse +50 (=100), then expense -50 (=50)
    }

    @Test
    void deleteReversesTheBalanceEffectAndRemovesReceipts() {
        Transaction existing = Transaction.builder()
                .id(9L).userId(USER).type(TransactionType.EXPENSE).walletId(1L)
                .amount(new BigDecimal("30.00")).occurredOn(LocalDate.now()).build();
        when(transactionRepository.findByIdAndUserId(9L, USER)).thenReturn(Optional.of(existing));
        Wallet w = wallet(1, "USD", "70.00"); // balance after the original expense

        service.delete(USER, 9L);

        assertBalance("100.00", w); // expense reversed (+30)
        verify(documentService).deleteAllForTransaction(USER, 9L);
        verify(transactionRepository).delete(existing);
    }

    @Test
    void transferToSameWalletIsRejected() {
        wallet(1, "USD", "100.00");
        assertThrows(BusinessException.class,
                () -> service.create(USER, req(TransactionType.TRANSFER, 1L, 1L, null, "10.00")));
    }

    @Test
    void expenseWithDestinationWalletIsRejected() {
        wallet(1, "USD", "100.00");
        assertThrows(BusinessException.class,
                () -> service.create(USER, req(TransactionType.EXPENSE, 1L, 2L, null, "10.00")));
    }

    @Test
    void transferWithCategoryIsRejected() {
        wallet(1, "USD", "100.00");
        lenient().when(walletRepository.findByIdAndUserId(2L, USER))
                .thenReturn(Optional.of(Wallet.builder().id(2L).userId(USER).currency("USD")
                        .balance(BigDecimal.ZERO).name("W2").build()));
        assertThrows(BusinessException.class,
                () -> service.create(USER, req(TransactionType.TRANSFER, 1L, 2L, 5L, "10.00")));
    }
}
