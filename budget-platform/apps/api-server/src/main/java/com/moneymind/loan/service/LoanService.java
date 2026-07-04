package com.moneymind.loan.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.loan.dto.LoanRequest;
import com.moneymind.loan.dto.LoanResponse;
import com.moneymind.loan.dto.RepaymentRequest;
import com.moneymind.loan.entity.Loan;
import com.moneymind.loan.entity.LoanStatus;
import com.moneymind.loan.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loanRepository;

    @Transactional(readOnly = true)
    public List<LoanResponse> list(Long userId) {
        return loanRepository.findByUserIdOrderByLentDateDescIdDesc(userId).stream()
                .map(LoanResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse get(Long userId, Long id) {
        return LoanResponse.from(findOwned(userId, id));
    }

    @Transactional
    public LoanResponse create(Long userId, LoanRequest request) {
        Loan loan = Loan.builder()
                .userId(userId)
                .borrower(request.borrower().trim())
                .amount(request.amount())
                .repaid(BigDecimal.ZERO)
                .status(LoanStatus.OUTSTANDING)
                .lentDate(request.lentDate())
                .dueDate(request.dueDate())
                .notes(request.notes())
                .build();
        return LoanResponse.from(loanRepository.save(loan));
    }

    @Transactional
    public LoanResponse update(Long userId, Long id, LoanRequest request) {
        Loan loan = findOwned(userId, id);
        loan.setBorrower(request.borrower().trim());
        loan.setAmount(request.amount());
        loan.setLentDate(request.lentDate());
        loan.setDueDate(request.dueDate());
        loan.setNotes(request.notes());
        recalcStatus(loan);
        return LoanResponse.from(loanRepository.save(loan));
    }

    @Transactional
    public LoanResponse recordRepayment(Long userId, Long id, RepaymentRequest request) {
        Loan loan = findOwned(userId, id);
        if (loan.getStatus() == LoanStatus.REPAID) {
            throw new BusinessException("Loan is already fully repaid", HttpStatus.BAD_REQUEST);
        }
        BigDecimal newRepaid = loan.getRepaid().add(request.amount());
        if (newRepaid.compareTo(loan.getAmount()) > 0) {
            throw new BusinessException(
                    "Repayment amount exceeds outstanding balance", HttpStatus.BAD_REQUEST);
        }
        loan.setRepaid(newRepaid);
        recalcStatus(loan);
        return LoanResponse.from(loanRepository.save(loan));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        loanRepository.delete(findOwned(userId, id));
    }

    private void recalcStatus(Loan loan) {
        int cmp = loan.getRepaid().compareTo(loan.getAmount());
        if (cmp >= 0) {
            loan.setStatus(LoanStatus.REPAID);
        } else if (loan.getRepaid().signum() > 0) {
            loan.setStatus(LoanStatus.PARTIAL);
        } else {
            loan.setStatus(LoanStatus.OUTSTANDING);
        }
    }

    private Loan findOwned(Long userId, Long id) {
        return loanRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", id));
    }
}
