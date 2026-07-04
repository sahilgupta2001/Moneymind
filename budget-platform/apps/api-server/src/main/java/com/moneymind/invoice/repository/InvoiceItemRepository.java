package com.moneymind.invoice.repository;

import com.moneymind.invoice.entity.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {
    List<InvoiceItem> findByInvoiceIdIn(Collection<Long> invoiceIds);
    void deleteByInvoiceId(Long invoiceId);
}
