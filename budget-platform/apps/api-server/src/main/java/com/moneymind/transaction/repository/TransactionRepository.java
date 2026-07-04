package com.moneymind.transaction.repository;

import com.moneymind.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>,
        JpaSpecificationExecutor<Transaction> {
    List<Transaction> findByUserIdOrderByOccurredOnDescIdDesc(Long userId);
    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    /** All transactions that affect a wallet — as source or as transfer destination. */
    @Query("SELECT t FROM Transaction t WHERE t.userId = :userId " +
            "AND (t.walletId = :walletId OR t.toWalletId = :walletId) " +
            "ORDER BY t.occurredOn DESC, t.id DESC")
    List<Transaction> findTouchingWallet(@Param("userId") Long userId, @Param("walletId") Long walletId);
    boolean existsByWalletIdOrToWalletId(Long walletId, Long toWalletId);
    boolean existsByCategoryId(Long categoryId);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
            "WHERE t.userId = :userId AND t.categoryId = :categoryId " +
            "AND t.type = com.moneymind.transaction.entity.TransactionType.EXPENSE " +
            "AND t.occurredOn BETWEEN :from AND :to")
    BigDecimal sumExpenses(@Param("userId") Long userId, @Param("categoryId") Long categoryId,
                           @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
            "WHERE t.userId = :userId AND t.categoryId IN :categoryIds " +
            "AND t.type = com.moneymind.transaction.entity.TransactionType.EXPENSE " +
            "AND t.occurredOn BETWEEN :from AND :to")
    BigDecimal sumExpensesInCategories(@Param("userId") Long userId,
                                       @Param("categoryIds") Collection<Long> categoryIds,
                                       @Param("from") LocalDate from, @Param("to") LocalDate to);
}
