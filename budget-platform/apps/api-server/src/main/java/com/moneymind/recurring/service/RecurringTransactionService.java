package com.moneymind.recurring.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.recurring.dto.RecurringTransactionRequest;
import com.moneymind.recurring.dto.RecurringTransactionResponse;
import com.moneymind.recurring.entity.RecurringTransaction;
import com.moneymind.recurring.repository.RecurringTransactionRepository;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.service.TransactionService;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecurringTransactionService {

    /** Safety cap so a far-past start date can't generate an unbounded number of transactions in one run. */
    private static final int MAX_CATCHUP = 1000;

    private final RecurringTransactionRepository recurringRepository;
    private final TransactionService transactionService;
    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<RecurringTransactionResponse> list(Long userId) {
        return recurringRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(rt -> toResponse(userId, rt))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecurringTransactionResponse get(Long userId, Long id) {
        return toResponse(userId, findOwned(userId, id));
    }

    @Transactional
    public RecurringTransactionResponse create(Long userId, RecurringTransactionRequest request) {
        validate(request);
        boolean transfer = request.type() == TransactionType.TRANSFER;
        RecurringTransaction rt = RecurringTransaction.builder()
                .userId(userId)
                .type(request.type())
                .walletId(request.walletId())
                .toWalletId(transfer ? request.toWalletId() : null)
                .categoryId(transfer ? null : request.categoryId())
                .amount(request.amount())
                .description(request.description())
                .frequency(request.frequency())
                .intervalCount(intervalOf(request))
                .startDate(request.startDate())
                .nextRunDate(request.startDate())
                .endDate(request.endDate())
                .active(true)
                .build();
        return toResponse(userId, recurringRepository.save(rt));
    }

    @Transactional
    public RecurringTransactionResponse update(Long userId, Long id, RecurringTransactionRequest request) {
        RecurringTransaction rt = findOwned(userId, id);
        validate(request);
        boolean transfer = request.type() == TransactionType.TRANSFER;
        rt.setType(request.type());
        rt.setWalletId(request.walletId());
        rt.setToWalletId(transfer ? request.toWalletId() : null);
        rt.setCategoryId(transfer ? null : request.categoryId());
        rt.setAmount(request.amount());
        rt.setDescription(request.description());
        rt.setFrequency(request.frequency());
        rt.setIntervalCount(intervalOf(request));
        rt.setStartDate(request.startDate());
        rt.setEndDate(request.endDate());
        // Keep next_run_date in sync if the schedule was pulled forward.
        if (rt.getNextRunDate().isBefore(request.startDate())) {
            rt.setNextRunDate(request.startDate());
        }
        return toResponse(userId, recurringRepository.save(rt));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        recurringRepository.delete(findOwned(userId, id));
    }

    // --- generation -------------------------------------------------------

    /** Materialize all of one user's due rules (manual "run now"); returns the count generated. */
    @Transactional
    public int processDue(Long userId) {
        LocalDate today = LocalDate.now();
        int total = 0;
        for (RecurringTransaction rt :
                recurringRepository.findByUserIdAndActiveTrueAndNextRunDateLessThanEqual(userId, today)) {
            total += materialize(rt, today);
        }
        return total;
    }

    /** Materialize every user's due rules (scheduled job); failures on one rule don't block others. */
    @Transactional
    public int processAllDue() {
        LocalDate today = LocalDate.now();
        int total = 0;
        for (RecurringTransaction rt : recurringRepository.findByActiveTrueAndNextRunDateLessThanEqual(today)) {
            try {
                total += materialize(rt, today);
            } catch (Exception e) {
                log.warn("Recurring rule {} failed to generate: {}", rt.getId(), e.getMessage());
            }
        }
        return total;
    }

    /** Generate a transaction for each occurrence due on or before {@code today}, advancing the rule. */
    private int materialize(RecurringTransaction rt, LocalDate today) {
        int count = 0;
        while (rt.isActive() && !rt.getNextRunDate().isAfter(today) && count < MAX_CATCHUP) {
            if (rt.getEndDate() != null && rt.getNextRunDate().isAfter(rt.getEndDate())) {
                rt.setActive(false);
                break;
            }
            TransactionRequest req = new TransactionRequest(
                    rt.getType(), rt.getWalletId(), rt.getToWalletId(), rt.getCategoryId(),
                    rt.getAmount(), rt.getDescription(), rt.getNextRunDate(),
                    null, null, null, null, null);
            transactionService.create(rt.getUserId(), req);
            count++;

            LocalDate next = rt.getFrequency().advance(rt.getNextRunDate(), rt.getIntervalCount());
            rt.setNextRunDate(next);
            if (rt.getEndDate() != null && next.isAfter(rt.getEndDate())) {
                rt.setActive(false);
            }
        }
        if (count > 0) {
            recurringRepository.save(rt);
        }
        return count;
    }

    // --- helpers ----------------------------------------------------------

    private int intervalOf(RecurringTransactionRequest request) {
        return request.intervalCount() == null ? 1 : request.intervalCount();
    }

    private void validate(RecurringTransactionRequest request) {
        if (request.type() == TransactionType.TRANSFER) {
            if (request.toWalletId() == null) {
                throw new BusinessException("A destination wallet is required for transfers", HttpStatus.BAD_REQUEST);
            }
            if (request.toWalletId().equals(request.walletId())) {
                throw new BusinessException("Source and destination wallets must differ", HttpStatus.BAD_REQUEST);
            }
            if (request.categoryId() != null) {
                throw new BusinessException("Transfers cannot have a category", HttpStatus.BAD_REQUEST);
            }
        } else if (request.toWalletId() != null) {
            throw new BusinessException("A destination wallet is only valid for transfers", HttpStatus.BAD_REQUEST);
        }
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("End date cannot be before the start date", HttpStatus.BAD_REQUEST);
        }
    }

    private RecurringTransaction findOwned(Long userId, Long id) {
        return recurringRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction", id));
    }

    private RecurringTransactionResponse toResponse(Long userId, RecurringTransaction rt) {
        String walletName = walletName(userId, rt.getWalletId());
        String toWalletName = rt.getToWalletId() != null ? walletName(userId, rt.getToWalletId()) : null;
        String categoryName = rt.getCategoryId() != null
                ? categoryRepository.findByIdAndUserId(rt.getCategoryId(), userId)
                        .map(c -> c.getName()).orElse(null)
                : null;
        return new RecurringTransactionResponse(
                rt.getId(), rt.getType(),
                rt.getWalletId(), walletName,
                rt.getToWalletId(), toWalletName,
                rt.getCategoryId(), categoryName,
                rt.getAmount(), rt.getDescription(),
                rt.getFrequency(), rt.getIntervalCount(),
                rt.getStartDate(), rt.getNextRunDate(), rt.getEndDate(),
                rt.isActive(), rt.getCreatedAt());
    }

    private String walletName(Long userId, Long walletId) {
        return walletRepository.findByIdAndUserId(walletId, userId)
                .map(w -> w.getName()).orElse(null);
    }
}
