package com.moneymind.wallet.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.wallet.dto.WalletRequest;
import com.moneymind.wallet.dto.WalletResponse;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import com.moneymind.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<WalletResponse> list(Long userId) {
        return walletRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(WalletResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public WalletResponse get(Long userId, Long walletId) {
        return WalletResponse.from(findOwned(userId, walletId));
    }

    @Transactional
    public WalletResponse create(Long userId, WalletRequest request) {
        if (walletRepository.existsByUserIdAndNameIgnoreCase(userId, request.name())) {
            throw new BusinessException("A wallet with this name already exists", HttpStatus.CONFLICT);
        }
        Wallet wallet = Wallet.builder()
                .userId(userId)
                .name(request.name())
                .type(request.type())
                .currency(request.currency())
                .balance(request.balance() != null ? request.balance() : BigDecimal.ZERO)
                .color(request.color())
                .icon(request.icon())
                .build();
        return WalletResponse.from(walletRepository.save(wallet));
    }

    @Transactional
    public WalletResponse update(Long userId, Long walletId, WalletRequest request) {
        Wallet wallet = findOwned(userId, walletId);
        if (!wallet.getName().equalsIgnoreCase(request.name())
                && walletRepository.existsByUserIdAndNameIgnoreCase(userId, request.name())) {
            throw new BusinessException("A wallet with this name already exists", HttpStatus.CONFLICT);
        }
        wallet.setName(request.name());
        wallet.setType(request.type());
        wallet.setCurrency(request.currency());
        if (request.balance() != null) {
            wallet.setBalance(request.balance());
        }
        wallet.setColor(request.color());
        wallet.setIcon(request.icon());
        return WalletResponse.from(walletRepository.save(wallet));
    }

    @Transactional
    public WalletResponse setArchived(Long userId, Long walletId, boolean archived) {
        Wallet wallet = findOwned(userId, walletId);
        wallet.setArchived(archived);
        return WalletResponse.from(walletRepository.save(wallet));
    }

    @Transactional
    public void adjustBalance(Long userId, Long walletId, BigDecimal delta) {
        Wallet wallet = findOwned(userId, walletId);
        wallet.setBalance(wallet.getBalance().add(delta));
        walletRepository.save(wallet);
    }

    @Transactional
    public void delete(Long userId, Long walletId) {
        Wallet wallet = findOwned(userId, walletId);
        if (transactionRepository.existsByWalletIdOrToWalletId(walletId, walletId)) {
            throw new BusinessException(
                    "This wallet has transactions; archive it instead of deleting", HttpStatus.CONFLICT);
        }
        walletRepository.delete(wallet);
    }

    private Wallet findOwned(Long userId, Long walletId) {
        return walletRepository.findByIdAndUserId(walletId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", walletId));
    }
}
