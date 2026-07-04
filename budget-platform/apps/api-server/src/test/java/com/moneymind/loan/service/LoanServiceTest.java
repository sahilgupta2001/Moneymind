package com.moneymind.loan.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.loan.dto.LoanRequest;
import com.moneymind.loan.dto.LoanResponse;
import com.moneymind.loan.dto.RepaymentRequest;
import com.moneymind.loan.entity.Loan;
import com.moneymind.loan.entity.LoanStatus;
import com.moneymind.loan.repository.LoanRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for loan repayment accounting and the OUTSTANDING → PARTIAL → REPAID status
 * machine. Over-repayment and repaying an already-settled loan must be rejected.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // save-returns-arg stub is unused by the rejection paths
class LoanServiceTest {

    private static final long USER = 3L;

    @Mock private LoanRepository loanRepository;
    @InjectMocks private LoanService service;

    @BeforeEach
    void saveReturnsItsArgument() {
        lenient().when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Loan loan(String amount, String repaid, LoanStatus status) {
        Loan l = Loan.builder()
                .id(9L).userId(USER).borrower("Bob")
                .amount(new BigDecimal(amount)).repaid(new BigDecimal(repaid))
                .status(status).lentDate(LocalDate.now()).build();
        when(loanRepository.findByIdAndUserId(9L, USER)).thenReturn(Optional.of(l));
        return l;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    @Test
    void createStartsOutstandingWithZeroRepaidAndTrimsBorrower() {
        LoanResponse res = service.create(USER,
                new LoanRequest("  Bob  ", new BigDecimal("100"), LocalDate.now(), null, null));
        assertEquals("Bob", res.borrower());
        assertEquals(LoanStatus.OUTSTANDING, res.status());
        assertAmount("0", res.repaid());
        assertAmount("100", res.outstanding());
    }

    @Test
    void partialRepaymentMovesToPartial() {
        loan("100", "0", LoanStatus.OUTSTANDING);
        LoanResponse res = service.recordRepayment(USER, 9L, new RepaymentRequest(new BigDecimal("40")));
        assertEquals(LoanStatus.PARTIAL, res.status());
        assertAmount("40", res.repaid());
        assertAmount("60", res.outstanding());
    }

    @Test
    void repaymentReachingTheFullAmountMarksRepaid() {
        loan("100", "60", LoanStatus.PARTIAL);
        LoanResponse res = service.recordRepayment(USER, 9L, new RepaymentRequest(new BigDecimal("40")));
        assertEquals(LoanStatus.REPAID, res.status());
        assertAmount("100", res.repaid());
        assertAmount("0", res.outstanding());
    }

    @Test
    void overpaymentIsRejected() {
        loan("100", "60", LoanStatus.PARTIAL);
        assertThrows(BusinessException.class,
                () -> service.recordRepayment(USER, 9L, new RepaymentRequest(new BigDecimal("50"))));
        verify(loanRepository, never()).save(any());
    }

    @Test
    void repayingAnAlreadyRepaidLoanIsRejected() {
        loan("100", "100", LoanStatus.REPAID);
        assertThrows(BusinessException.class,
                () -> service.recordRepayment(USER, 9L, new RepaymentRequest(new BigDecimal("1"))));
        verify(loanRepository, never()).save(any());
    }
}
