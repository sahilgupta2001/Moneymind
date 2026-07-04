package com.moneymind.reconciliation.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.reconciliation.dto.ReconciliationResponse;
import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.repository.TransactionRepository;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public ReconciliationResponse forWallet(Long userId, Long walletId) {
        Wallet wallet = walletRepository.findByIdAndUserId(walletId, userId)
                .orElseThrow(() -> new BusinessException("Wallet not found", HttpStatus.NOT_FOUND));

        List<Transaction> txns = transactionRepository.findTouchingWallet(userId, walletId);
        BigDecimal unreconciledNet = BigDecimal.ZERO;
        int unreconciledCount = 0;
        List<ReconciliationResponse.ReconLine> lines = new ArrayList<>();

        for (Transaction t : txns) {
            BigDecimal effect = effectOnWallet(t, walletId);
            if (!t.isReconciled()) {
                unreconciledNet = unreconciledNet.add(effect);
                unreconciledCount++;
            }
            lines.add(new ReconciliationResponse.ReconLine(
                    t.getId(), t.getOccurredOn(),
                    t.getDescription() != null ? t.getDescription() : t.getType().name(),
                    t.getType(), effect, t.isReconciled()));
        }

        BigDecimal clearedBalance = wallet.getBalance().subtract(unreconciledNet);
        return new ReconciliationResponse(
                wallet.getId(), wallet.getName(), wallet.getCurrency(),
                wallet.getBalance(), clearedBalance, unreconciledCount, lines);
    }

    /** Signed effect of a transaction on the given wallet (source side negative, destination positive). */
    private static BigDecimal effectOnWallet(Transaction t, Long walletId) {
        return switch (t.getType()) {
            case INCOME -> walletId.equals(t.getWalletId()) ? t.getAmount() : BigDecimal.ZERO;
            case EXPENSE -> walletId.equals(t.getWalletId()) ? t.getAmount().negate() : BigDecimal.ZERO;
            case TRANSFER -> {
                if (walletId.equals(t.getWalletId())) {
                    yield t.getAmount().negate();
                }
                if (walletId.equals(t.getToWalletId())) {
                    yield t.getToAmount() != null ? t.getToAmount() : t.getAmount();
                }
                yield BigDecimal.ZERO;
            }
        };
    }
}
