package com.moneymind.ledger.repository;

import com.moneymind.ledger.entity.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, Long> {
    List<LedgerAccount> findByUserIdOrderByAccountTypeAscNameAsc(Long userId);
    Optional<LedgerAccount> findByUserIdAndWalletId(Long userId, Long walletId);
    Optional<LedgerAccount> findByUserIdAndCategoryId(Long userId, Long categoryId);
    Optional<LedgerAccount> findByUserIdAndCode(Long userId, String code);
}
