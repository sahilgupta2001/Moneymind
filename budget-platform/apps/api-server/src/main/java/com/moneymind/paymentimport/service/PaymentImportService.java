package com.moneymind.paymentimport.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.auth.entity.User;
import com.moneymind.auth.repository.UserRepository;
import com.moneymind.category.entity.Category;
import com.moneymind.category.entity.CategoryType;
import com.moneymind.category.repository.CategoryRepository;
import com.moneymind.paymentimport.dto.ApiKeyResponse;
import com.moneymind.paymentimport.dto.PendingImportResponse;
import com.moneymind.paymentimport.entity.ImportSource;
import com.moneymind.paymentimport.entity.ImportStatus;
import com.moneymind.paymentimport.entity.PaymentDirection;
import com.moneymind.paymentimport.entity.PendingImport;
import com.moneymind.paymentimport.repository.PendingImportRepository;
import com.moneymind.transaction.dto.TransactionRequest;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.service.TransactionService;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PaymentImportService {

    private final PaymentMessageParser parser;
    private final PendingImportRepository repository;
    private final WalletRepository walletRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TransactionService transactionService;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Parse a payment message and stage it for review. Idempotent per user: the same message
     * (by normalized hash) returns the already-staged item instead of creating a duplicate.
     */
    @Transactional
    public PendingImportResponse parseAndStage(Long userId, String rawText, ImportSource source) {
        final String baseKey = dedupeKey(rawText);
        var existing = repository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, ImportStatus.PENDING).stream()
                .filter(p -> p.getDedupeKey().equals(baseKey))
                .findFirst();
        if (existing.isPresent()) {
            return PendingImportResponse.from(existing.get());
        }
        // Already imported/rejected before — re-stage a fresh copy so the user can act again,
        // using a salted key so the unique index doesn't collide.
        String dedupeKey = repository.existsByUserIdAndDedupeKey(userId, baseKey)
                ? dedupeKey(rawText + ":" + System.currentTimeMillis())
                : baseKey;

        ParsedPayment parsed = parser.parse(rawText);

        Long walletId = suggestWallet(userId, parsed.currency());
        Long categoryId = suggestCategory(userId, parsed);

        PendingImport pending = PendingImport.builder()
                .userId(userId)
                .rawText(rawText.length() > 2000 ? rawText.substring(0, 2000) : rawText)
                .amount(parsed.amount())
                .currency(parsed.currency())
                .direction(parsed.direction())
                .merchant(parsed.merchant())
                .occurredOn(parsed.occurredOn())
                .suggestedWalletId(walletId)
                .suggestedCategoryId(categoryId)
                .status(ImportStatus.PENDING)
                .dedupeKey(dedupeKey)
                .confidence(parsed.confidence())
                .source(source)
                .build();
        repository.save(pending);
        return PendingImportResponse.from(pending);
    }

    @Transactional(readOnly = true)
    public List<PendingImportResponse> listPending(Long userId) {
        return repository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, ImportStatus.PENDING).stream()
                .map(PendingImportResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long pendingCount(Long userId) {
        return repository.countByUserIdAndStatus(userId, ImportStatus.PENDING);
    }

    /** Turn a staged import into a real transaction, then mark it CONFIRMED. */
    @Transactional
    public void confirm(Long userId, Long id, Long walletId, Long categoryId) {
        PendingImport pending = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Pending import", id));
        if (pending.getStatus() != ImportStatus.PENDING) {
            throw new BusinessException("This import has already been processed", HttpStatus.CONFLICT);
        }
        if (pending.getAmount() == null || pending.getAmount().signum() <= 0) {
            throw new BusinessException("Cannot confirm: no valid amount was parsed", HttpStatus.BAD_REQUEST);
        }
        TransactionType type = pending.getDirection() == PaymentDirection.CREDIT
                ? TransactionType.INCOME : TransactionType.EXPENSE;
        String description = pending.getMerchant() != null ? pending.getMerchant() : "Imported payment";

        TransactionRequest request = new TransactionRequest(
                type, walletId, null, categoryId, pending.getAmount(), description, pending.getOccurredOn(),
                null, null, null, null, null);
        // Reuses all validation, balance updates and multi-currency handling.
        transactionService.create(userId, request);

        pending.setStatus(ImportStatus.CONFIRMED);
        repository.save(pending);
    }

    @Transactional
    public void reject(Long userId, Long id) {
        PendingImport pending = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Pending import", id));
        pending.setStatus(ImportStatus.REJECTED);
        repository.save(pending);
    }

    /** Generate (or rotate) the per-user webhook API key; returned once for the user to copy. */
    @Transactional
    public ApiKeyResponse generateApiKey(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        byte[] raw = new byte[32];
        secureRandom.nextBytes(raw);
        String key = "mmik_" + Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        user.setIngestApiKey(key);
        userRepository.save(user);
        return new ApiKeyResponse(key, "/ingest/payment");
    }

    // --- suggestions ------------------------------------------------------

    private Long suggestWallet(Long userId, String currency) {
        List<Wallet> wallets = walletRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(w -> !w.isArchived())
                .toList();
        if (wallets.isEmpty()) {
            return null;
        }
        if (currency != null) {
            for (Wallet w : wallets) {
                if (currency.equalsIgnoreCase(w.getCurrency())) {
                    return w.getId();
                }
            }
        }
        return wallets.get(0).getId();
    }

    private Long suggestCategory(Long userId, ParsedPayment parsed) {
        if (parsed.merchant() == null) {
            return null;
        }
        CategoryType wanted = parsed.direction() == PaymentDirection.CREDIT
                ? CategoryType.INCOME : CategoryType.EXPENSE;
        String merchant = parsed.merchant().toLowerCase(Locale.ROOT);
        for (Category c : categoryRepository.findByUserIdOrderByCreatedAtAsc(userId)) {
            if (c.getType() != wanted || c.isArchived()) {
                continue;
            }
            String name = c.getName().toLowerCase(Locale.ROOT);
            if (merchant.contains(name) || name.contains(merchant)) {
                return c.getId();
            }
        }
        return null;
    }

    // --- helpers ----------------------------------------------------------

    /** Stable key from the normalized message so the same SMS can't be staged twice. */
    private String dedupeKey(String rawText) {
        String normalized = rawText.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            // SHA-256 is always available; fall back to a length-bounded normalized string.
            return normalized.length() > 64 ? normalized.substring(0, 64) : normalized;
        }
    }
}
