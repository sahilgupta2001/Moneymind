package com.moneymind.invoice.repository;

import com.moneymind.invoice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByUserIdOrderByInvoiceDateDescIdDesc(Long userId);
    Optional<Invoice> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
