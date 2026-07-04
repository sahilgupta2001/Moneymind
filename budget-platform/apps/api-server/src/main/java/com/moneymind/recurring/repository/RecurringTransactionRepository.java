package com.moneymind.recurring.repository;

import com.moneymind.recurring.entity.RecurringTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringTransactionRepository extends JpaRepository<RecurringTransaction, Long> {

    List<RecurringTransaction> findByUserIdOrderByCreatedAtAsc(Long userId);

    Optional<RecurringTransaction> findByIdAndUserId(Long id, Long userId);

    /** Due rules for one user (manual "run now"). */
    List<RecurringTransaction> findByUserIdAndActiveTrueAndNextRunDateLessThanEqual(Long userId, LocalDate date);

    /** All due rules across users (scheduled job). */
    List<RecurringTransaction> findByActiveTrueAndNextRunDateLessThanEqual(LocalDate date);
}
