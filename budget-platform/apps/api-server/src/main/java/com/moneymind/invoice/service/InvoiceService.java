package com.moneymind.invoice.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.invoice.dto.InvoiceRequest;
import com.moneymind.invoice.dto.InvoiceResponse;
import com.moneymind.invoice.entity.Invoice;
import com.moneymind.invoice.entity.InvoiceItem;
import com.moneymind.invoice.entity.InvoiceStatus;
import com.moneymind.invoice.repository.InvoiceItemRepository;
import com.moneymind.invoice.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository itemRepository;

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list(Long userId) {
        List<Invoice> invoices = invoiceRepository.findByUserIdOrderByInvoiceDateDescIdDesc(userId);
        if (invoices.isEmpty()) return List.of();
        Map<Long, List<InvoiceItem>> itemsByInvoice = new HashMap<>();
        for (InvoiceItem it : itemRepository.findByInvoiceIdIn(invoices.stream().map(Invoice::getId).toList())) {
            itemsByInvoice.computeIfAbsent(it.getInvoiceId(), k -> new ArrayList<>()).add(it);
        }
        LocalDate today = LocalDate.now();
        return invoices.stream().map(inv -> toResponse(inv, itemsByInvoice.getOrDefault(inv.getId(), List.of()), today)).toList();
    }

    @Transactional
    public InvoiceResponse create(Long userId, InvoiceRequest request) {
        BigDecimal subtotal = BigDecimal.ZERO, taxTotal = BigDecimal.ZERO;
        List<InvoiceItem> items = new ArrayList<>();
        for (InvoiceRequest.Item i : request.items()) {
            BigDecimal qty = nz(i.quantity(), BigDecimal.ONE);
            BigDecimal price = nz(i.unitPrice(), BigDecimal.ZERO);
            BigDecimal rate = nz(i.gstRate(), BigDecimal.ZERO);
            BigDecimal lineSub = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTax = lineSub.multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineSub);
            taxTotal = taxTotal.add(lineTax);
            items.add(InvoiceItem.builder()
                    .description(i.description()).quantity(qty).unitPrice(price).gstRate(rate).build());
        }
        BigDecimal total = subtotal.add(taxTotal);

        Invoice invoice = invoiceRepository.save(Invoice.builder()
                .userId(userId)
                .invoiceNumber(nextNumber(userId))
                .customerName(request.customerName())
                .invoiceDate(request.invoiceDate())
                .dueDate(request.dueDate())
                .status(InvoiceStatus.UNPAID)
                .notes(request.notes())
                .subtotal(subtotal).taxTotal(taxTotal).total(total)
                .build());
        for (InvoiceItem it : items) {
            it.setInvoiceId(invoice.getId());
            itemRepository.save(it);
        }
        return toResponse(invoice, items, LocalDate.now());
    }

    @Transactional
    public InvoiceResponse setPaid(Long userId, Long id, boolean paid) {
        Invoice inv = invoiceRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
        inv.setStatus(paid ? InvoiceStatus.PAID : InvoiceStatus.UNPAID);
        invoiceRepository.save(inv);
        return toResponse(inv, itemRepository.findByInvoiceIdIn(List.of(inv.getId())), LocalDate.now());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Invoice inv = invoiceRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
        itemRepository.deleteByInvoiceId(inv.getId());
        invoiceRepository.delete(inv);
    }

    private String nextNumber(Long userId) {
        long n = invoiceRepository.countByUserId(userId) + 1;
        return String.format("INV-%04d", n);
    }

    private static BigDecimal nz(BigDecimal v, BigDecimal dflt) {
        return v != null ? v : dflt;
    }

    private InvoiceResponse toResponse(Invoice inv, List<InvoiceItem> items, LocalDate today) {
        boolean overdue = inv.getStatus() == InvoiceStatus.UNPAID
                && inv.getDueDate() != null && inv.getDueDate().isBefore(today);
        List<InvoiceResponse.Item> itemDtos = items.stream().map(it -> {
            BigDecimal lineSub = it.getQuantity().multiply(it.getUnitPrice());
            BigDecimal lineTotal = lineSub.add(lineSub.multiply(it.getGstRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))
                    .setScale(2, RoundingMode.HALF_UP);
            return new InvoiceResponse.Item(it.getDescription(), it.getQuantity(), it.getUnitPrice(), it.getGstRate(), lineTotal);
        }).toList();
        return new InvoiceResponse(inv.getId(), inv.getInvoiceNumber(), inv.getCustomerName(),
                inv.getInvoiceDate(), inv.getDueDate(), inv.getStatus(), overdue, inv.getNotes(),
                inv.getSubtotal(), inv.getTaxTotal(), inv.getTotal(), itemDtos, inv.getCreatedAt());
    }
}
