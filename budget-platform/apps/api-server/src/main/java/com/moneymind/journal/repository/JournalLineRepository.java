package com.moneymind.journal.repository;

import com.moneymind.journal.entity.JournalLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface JournalLineRepository extends JpaRepository<JournalLine, Long> {

    void deleteByEntryId(Long entryId);

    List<JournalLine> findByEntryIdIn(java.util.Collection<Long> entryIds);

    /** Per-account debit/credit totals for a user, up to (and including) asOf. Returns [accountId, debitSum, creditSum]. */
    @Query(value = """
            SELECT l.account_id, COALESCE(SUM(l.debit), 0), COALESCE(SUM(l.credit), 0)
            FROM journal_lines l
            JOIN journal_entries e ON l.entry_id = e.id
            WHERE e.user_id = :userId AND e.entry_date <= :asOf
            GROUP BY l.account_id
            """, nativeQuery = true)
    List<Object[]> accountBalances(@Param("userId") Long userId, @Param("asOf") LocalDate asOf);

    /** Per-account debit/credit totals within [from, to] (for period statements like P&L). */
    @Query(value = """
            SELECT l.account_id, COALESCE(SUM(l.debit), 0), COALESCE(SUM(l.credit), 0)
            FROM journal_lines l
            JOIN journal_entries e ON l.entry_id = e.id
            WHERE e.user_id = :userId AND e.entry_date BETWEEN :from AND :to
            GROUP BY l.account_id
            """, nativeQuery = true)
    List<Object[]> accountBalancesBetween(@Param("userId") Long userId,
                                          @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Net (debit − credit) currently posted to a single account. */
    @Query(value = "SELECT COALESCE(SUM(debit),0) - COALESCE(SUM(credit),0) FROM journal_lines WHERE account_id = :accountId",
            nativeQuery = true)
    BigDecimal netForAccount(@Param("accountId") Long accountId);
}
