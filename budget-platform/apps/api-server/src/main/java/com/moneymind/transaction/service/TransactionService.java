package com.moneymind.transaction.service;

import com.moneymind.apiserver.dto.PageResponse;
import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.document.service.DocumentService;
import com.moneymind.journal.service.JournalPostingService;
import com.moneymind.shared.events.EventPublisher;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.dto.TransactionResponse;
import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.event.TransactionCreatedEvent;
import com.moneymind.transaction.event.TransactionDeletedEvent;
import com.moneymind.transaction.event.TransactionUpdatedEvent;
import com.moneymind.transaction.repository.TransactionRepository;
import com.moneymind.transaction.repository.TransactionSpecification;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;
    private final DocumentService documentService;
    private final EventPublisher eventPublisher;
    private final ExchangeRateService exchangeRateService;
    private final JournalPostingService journalPostingService;

    /** Returns all matching transactions without pagination — for internal use by reports etc. */
    @Transactional(readOnly = true)
    public List<TransactionResponse> listAll(Long userId, TransactionFilter filter) {
        var spec = TransactionSpecification.filter(
                userId, filter.walletId(), filter.categoryId(), filter.type(), filter.from(), filter.to());
        var sort = Sort.by(Sort.Direction.DESC, "occurredOn").and(Sort.by(Sort.Direction.DESC, "id"));
        Map<Long, String> walletNames = walletNameMap(userId);
        Map<Long, String> categoryNames = categoryNameMap(userId);
        return transactionRepository.findAll(spec, sort).stream()
                .map(tx -> toResponse(tx, walletNames, categoryNames))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> list(Long userId, TransactionFilter filter, int page, int size) {
        var spec = TransactionSpecification.filter(
                userId, filter.walletId(), filter.categoryId(), filter.type(), filter.from(), filter.to());
        var pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "occurredOn").and(Sort.by(Sort.Direction.DESC, "id")));
        var txPage = transactionRepository.findAll(spec, pageable);
        Map<Long, String> walletNames = walletNameMap(userId);
        Map<Long, String> categoryNames = categoryNameMap(userId);
        return PageResponse.of(txPage, tx -> toResponse(tx, walletNames, categoryNames));
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(Long userId, Long id) {
        return toResponse(findOwned(userId, id), walletNameMap(userId), categoryNameMap(userId));
    }

    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        validate(userId, request);
        Transaction tx = Transaction.builder()
                .userId(userId)
                .type(request.type())
                .walletId(request.walletId())
                .toWalletId(request.type() == TransactionType.TRANSFER ? request.toWalletId() : null)
                .categoryId(request.type() == TransactionType.TRANSFER ? null : request.categoryId())
                .amount(request.amount())
                .toAmount(computeToAmount(userId, request))
                .description(request.description())
                .gstRate(request.gstRate())
                .hsnSac(request.hsnSac())
                .deductionSection(request.deductionSection())
                .businessExpense(Boolean.TRUE.equals(request.businessExpense()))
                .tdsAmount(request.tdsAmount())
                .occurredOn(request.occurredOn() != null ? request.occurredOn() : LocalDate.now())
                .build();

        Map<Long, BigDecimal> deltas = new HashMap<>();
        accumulate(deltas, tx, 1);
        applyDeltas(userId, deltas);

        transactionRepository.save(tx);
        journalPostingService.postForTransaction(userId, tx);
        eventPublisher.publish(TransactionCreatedEvent.of(
                userId, tx.getId(), tx.getType(), tx.getAmount(), tx.getWalletId(),
                tx.getCategoryId(), tx.getOccurredOn()));
        return toResponse(tx, walletNameMap(userId), categoryNameMap(userId));
    }

    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        Transaction tx = findOwned(userId, id);
        validate(userId, request);

        Map<Long, BigDecimal> deltas = new HashMap<>();
        accumulate(deltas, tx, -1); // reverse the existing effect

        tx.setType(request.type());
        tx.setWalletId(request.walletId());
        tx.setToWalletId(request.type() == TransactionType.TRANSFER ? request.toWalletId() : null);
        tx.setCategoryId(request.type() == TransactionType.TRANSFER ? null : request.categoryId());
        tx.setAmount(request.amount());
        tx.setToAmount(computeToAmount(userId, request));
        tx.setDescription(request.description());
        tx.setGstRate(request.gstRate());
        tx.setHsnSac(request.hsnSac());
        tx.setDeductionSection(request.deductionSection());
        tx.setBusinessExpense(Boolean.TRUE.equals(request.businessExpense()));
        tx.setTdsAmount(request.tdsAmount());
        tx.setOccurredOn(request.occurredOn() != null ? request.occurredOn() : LocalDate.now());

        accumulate(deltas, tx, 1); // apply the new effect
        applyDeltas(userId, deltas);

        transactionRepository.save(tx);
        journalPostingService.postForTransaction(userId, tx); // reverses + re-posts
        eventPublisher.publish(TransactionUpdatedEvent.of(
                userId, tx.getId(), tx.getType(), tx.getAmount(), tx.getWalletId(),
                tx.getCategoryId(), tx.getOccurredOn()));
        return toResponse(tx, walletNameMap(userId), categoryNameMap(userId));
    }

    /** Toggle a transaction's reconciled flag (bank reconciliation). Does not affect balances. */
    @Transactional
    public TransactionResponse setReconciled(Long userId, Long id, boolean reconciled) {
        Transaction tx = findOwned(userId, id);
        tx.setReconciled(reconciled);
        transactionRepository.save(tx);
        return toResponse(tx, walletNameMap(userId), categoryNameMap(userId));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Transaction tx = findOwned(userId, id);
        Map<Long, BigDecimal> deltas = new HashMap<>();
        accumulate(deltas, tx, -1); // reverse the effect
        applyDeltas(userId, deltas);
        documentService.deleteAllForTransaction(userId, id); // drop receipts (FK) + their files
        transactionRepository.delete(tx);
        journalPostingService.reverseForTransaction(userId, id);
        eventPublisher.publish(TransactionDeletedEvent.of(
                userId, id, tx.getType(), tx.getAmount(), tx.getWalletId()));
    }

    // --- validation -------------------------------------------------------

    private void validate(Long userId, TransactionRequest request) {
        Wallet source = walletRepository.findByIdAndUserId(request.walletId(), userId)
                .orElseThrow(() -> new BusinessException("Wallet not found", HttpStatus.BAD_REQUEST));

        if (request.type() == TransactionType.TRANSFER) {
            if (request.categoryId() != null) {
                throw new BusinessException("Transfers cannot have a category", HttpStatus.BAD_REQUEST);
            }
            if (request.toWalletId() == null) {
                throw new BusinessException("A destination wallet is required for transfers", HttpStatus.BAD_REQUEST);
            }
            if (request.toWalletId().equals(request.walletId())) {
                throw new BusinessException("Source and destination wallets must differ", HttpStatus.BAD_REQUEST);
            }
            // Destination must exist; cross-currency is now allowed and converted at computeToAmount().
            walletRepository.findByIdAndUserId(request.toWalletId(), userId)
                    .orElseThrow(() -> new BusinessException("Destination wallet not found", HttpStatus.BAD_REQUEST));
        } else {
            if (request.toWalletId() != null) {
                throw new BusinessException("A destination wallet is only valid for transfers", HttpStatus.BAD_REQUEST);
            }
            if (request.categoryId() != null) {
                Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                        .orElseThrow(() -> new BusinessException("Category not found", HttpStatus.BAD_REQUEST));
                CategoryType expected = request.type() == TransactionType.INCOME
                        ? CategoryType.INCOME : CategoryType.EXPENSE;
                if (category.getType() != expected) {
                    throw new BusinessException("Category type must match the transaction type", HttpStatus.BAD_REQUEST);
                }
            }
        }
    }

    /**
     * For a cross-currency transfer, returns the amount credited to the destination wallet
     * (converted into its currency). Returns null for non-transfers and same-currency transfers.
     */
    private BigDecimal computeToAmount(Long userId, TransactionRequest request) {
        if (request.type() != TransactionType.TRANSFER) {
            return null;
        }
        Wallet source = walletRepository.findByIdAndUserId(request.walletId(), userId)
                .orElseThrow(() -> new BusinessException("Wallet not found", HttpStatus.BAD_REQUEST));
        Wallet dest = walletRepository.findByIdAndUserId(request.toWalletId(), userId)
                .orElseThrow(() -> new BusinessException("Destination wallet not found", HttpStatus.BAD_REQUEST));
        if (source.getCurrency().equals(dest.getCurrency())) {
            return null;
        }
        return exchangeRateService.convert(userId, request.amount(), source.getCurrency(), dest.getCurrency());
    }

    // --- balance effects --------------------------------------------------

    /** Accumulate a transaction's balance effect into the per-wallet delta map. sign=1 applies, sign=-1 reverses. */
    private void accumulate(Map<Long, BigDecimal> deltas, Transaction tx, int sign) {
        BigDecimal signed = tx.getAmount().multiply(BigDecimal.valueOf(sign));
        switch (tx.getType()) {
            case INCOME -> add(deltas, tx.getWalletId(), signed);
            case EXPENSE -> add(deltas, tx.getWalletId(), signed.negate());
            case TRANSFER -> {
                add(deltas, tx.getWalletId(), signed.negate());
                // Cross-currency transfers credit the destination in its own currency (toAmount).
                BigDecimal destAmount = tx.getToAmount() != null ? tx.getToAmount() : tx.getAmount();
                add(deltas, tx.getToWalletId(), destAmount.multiply(BigDecimal.valueOf(sign)));
            }
        }
    }

    private void add(Map<Long, BigDecimal> deltas, Long walletId, BigDecimal delta) {
        deltas.merge(walletId, delta, BigDecimal::add);
    }

    private void applyDeltas(Long userId, Map<Long, BigDecimal> deltas) {
        for (Map.Entry<Long, BigDecimal> entry : deltas.entrySet()) {
            if (entry.getValue().signum() == 0) {
                continue;
            }
            Wallet wallet = walletRepository.findByIdAndUserId(entry.getKey(), userId)
                    .orElseThrow(() -> new BusinessException("Wallet not found", HttpStatus.BAD_REQUEST));
            wallet.setBalance(wallet.getBalance().add(entry.getValue()));
            walletRepository.save(wallet);
        }
    }

    // --- helpers ----------------------------------------------------------

    private Transaction findOwned(Long userId, Long id) {
        return transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", id));
    }

    private Map<Long, String> walletNameMap(Long userId) {
        Map<Long, String> map = new HashMap<>();
        walletRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .forEach(w -> map.put(w.getId(), w.getName()));
        return map;
    }

    private Map<Long, String> categoryNameMap(Long userId) {
        Map<Long, String> map = new HashMap<>();
        categoryRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .forEach(c -> map.put(c.getId(), c.getName()));
        return map;
    }

    private TransactionResponse toResponse(Transaction tx, Map<Long, String> walletNames, Map<Long, String> categoryNames) {
        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getWalletId(),
                walletNames.get(tx.getWalletId()),
                tx.getToWalletId(),
                tx.getToWalletId() != null ? walletNames.get(tx.getToWalletId()) : null,
                tx.getCategoryId(),
                tx.getCategoryId() != null ? categoryNames.get(tx.getCategoryId()) : null,
                tx.getAmount(),
                tx.getToAmount(),
                tx.getDescription(),
                tx.getOccurredOn(),
                tx.getGstRate(),
                tx.getHsnSac(),
                tx.getDeductionSection(),
                tx.isBusinessExpense(),
                tx.getTdsAmount(),
                tx.isReconciled(),
                tx.getCreatedAt()
        );
    }

    // --- filtering --------------------------------------------------------

    public record TransactionFilter(
            Long walletId, Long categoryId, TransactionType type, LocalDate from, LocalDate to) {}
}
