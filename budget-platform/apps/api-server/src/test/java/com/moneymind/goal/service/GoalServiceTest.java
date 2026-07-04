package com.moneymind.goal.service;

import com.moneymind.goal.dto.ContributionRequest;
import com.moneymind.goal.entity.Goal;
import com.moneymind.goal.event.GoalAchievedEvent;
import com.moneymind.goal.repository.GoalRepository;
import com.moneymind.shared.events.EventPublisher;
import com.moneymind.wallet.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for goal contributions: the zero-clamp on withdrawals, the "credit only the actual
 * (post-clamp) delta back to the wallet" rule, and the once-only GoalAchievedEvent on crossing
 * the target.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) // save-returns-arg stub isn't hit by every path
class GoalServiceTest {

    private static final long USER = 2L;
    private static final long GOAL = 9L;
    private static final long WALLET = 4L;

    @Mock private GoalRepository goalRepository;
    @Mock private WalletService walletService;
    @Mock private EventPublisher eventPublisher;
    @InjectMocks private GoalService service;

    @BeforeEach
    void saveReturnsItsArgument() {
        lenient().when(goalRepository.save(any(Goal.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Goal goal(String target, String current) {
        Goal g = Goal.builder()
                .id(GOAL).userId(USER).name("Trip")
                .targetAmount(new BigDecimal(target)).currentAmount(new BigDecimal(current)).build();
        when(goalRepository.findByIdAndUserId(GOAL, USER)).thenReturn(Optional.of(g));
        return g;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    private BigDecimal capturedWalletDelta() {
        ArgumentCaptor<BigDecimal> captor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(walletService).adjustBalance(eq(USER), eq(WALLET), captor.capture());
        return captor.getValue();
    }

    @Test
    void contributeIncreasesSavedAmount() {
        goal("1000", "0");
        var res = service.contribute(USER, GOAL, new ContributionRequest(new BigDecimal("250"), null));
        assertAmount("250", res.currentAmount());
        assertAmount("750", res.remaining());
        assertFalse(res.achieved());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void contributeFromAWalletDeductsTheContributedAmount() {
        goal("1000", "0");
        service.contribute(USER, GOAL, new ContributionRequest(new BigDecimal("200"), WALLET));
        assertAmount("-200", capturedWalletDelta()); // wallet is debited by the contribution
    }

    @Test
    void crossingTheTargetPublishesAchievedEventOnce() {
        goal("1000", "800");
        var res = service.contribute(USER, GOAL, new ContributionRequest(new BigDecimal("200"), null));
        assertTrue(res.achieved());
        assertAmount("0", res.remaining());
        verify(eventPublisher).publish(any(GoalAchievedEvent.class));
    }

    @Test
    void contributingToAnAlreadyAchievedGoalDoesNotRepublish() {
        goal("1000", "1000");
        service.contribute(USER, GOAL, new ContributionRequest(new BigDecimal("50"), null));
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void withdrawalClampsAtZeroAndCreditsOnlyWhatWasSaved() {
        goal("1000", "100");
        // Withdraw more than is saved: balance clamps to 0 and the wallet is credited only 100.
        var res = service.contribute(USER, GOAL, new ContributionRequest(new BigDecimal("-150"), WALLET));
        assertAmount("0", res.currentAmount());
        assertAmount("100", capturedWalletDelta());
    }
}
