package com.moneymind.analytics.repository;

import com.moneymind.transaction.entity.Transaction;
import com.moneymind.transaction.entity.TransactionType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Read-only aggregation queries over the Transaction entity. Kept separate from
 * TransactionRepository so the analytics module owns its own reporting reads.
 *
 * <p>Sums are grouped by the source wallet's currency so the service layer can
 * convert each slice into the user's base currency before combining — summing raw
 * amounts across wallets of different currencies would be meaningless.
 */
public interface AnalyticsRepository extends Repository<Transaction, Long> {

    @Query("SELECT w.currency AS currency, COALESCE(SUM(t.amount), 0) AS total " +
            "FROM Transaction t, com.moneymind.wallet.entity.Wallet w " +
            "WHERE w.id = t.walletId AND t.userId = :userId AND t.type = :type " +
            "AND t.occurredOn BETWEEN :from AND :to " +
            "GROUP BY w.currency")
    List<CurrencyTotal> sumByTypeAndCurrency(@Param("userId") Long userId, @Param("type") TransactionType type,
                                             @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT t.categoryId AS categoryId, w.currency AS currency, COALESCE(SUM(t.amount), 0) AS total " +
            "FROM Transaction t, com.moneymind.wallet.entity.Wallet w " +
            "WHERE w.id = t.walletId AND t.userId = :userId AND t.type = :type " +
            "AND t.occurredOn BETWEEN :from AND :to " +
            "GROUP BY t.categoryId, w.currency")
    List<CategoryCurrencyTotal> sumByCategoryAndCurrency(@Param("userId") Long userId, @Param("type") TransactionType type,
                                                         @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Projection: total transaction amount for a single wallet currency. */
    interface CurrencyTotal {
        String getCurrency();
        BigDecimal getTotal();
    }

    /** Projection: total transaction amount grouped by category ({@code categoryId} may be null) and currency. */
    interface CategoryCurrencyTotal {
        Long getCategoryId();
        String getCurrency();
        BigDecimal getTotal();
    }
}
