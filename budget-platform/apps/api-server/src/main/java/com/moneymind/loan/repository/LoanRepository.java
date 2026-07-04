package com.moneymind.loan.repository;

import com.moneymind.loan.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByUserIdOrderByLentDateDescIdDesc(Long userId);
    Optional<Loan> findByIdAndUserId(Long id, Long userId);
}
