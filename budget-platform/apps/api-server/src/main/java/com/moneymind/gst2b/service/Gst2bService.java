package com.moneymind.gst2b.service;

import com.moneymind.apiserver.exception.ResourceNotFoundException;
import com.moneymind.gst2b.dto.Gst2bRequest;
import com.moneymind.gst2b.dto.Gst2bResponse;
import com.moneymind.gst2b.dto.Gst2bSummaryResponse;
import com.moneymind.gst2b.entity.Gst2bEntry;
import com.moneymind.gst2b.repository.Gst2bEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class Gst2bService {

    private final Gst2bEntryRepository repository;

    @Transactional(readOnly = true)
    public Gst2bSummaryResponse summary(Long userId) {
        List<Gst2bEntry> entries = repository.findByUserIdOrderByInvoiceDateDescIdDesc(userId);
        BigDecimal total = BigDecimal.ZERO, matched = BigDecimal.ZERO;
        int pendingCount = 0;
        for (Gst2bEntry e : entries) {
            total = total.add(e.getGstAmount());
            if (e.isMatched()) {
                matched = matched.add(e.getGstAmount());
            } else {
                pendingCount++;
            }
        }
        return new Gst2bSummaryResponse(
                entries.stream().map(Gst2bResponse::from).toList(),
                total, matched, total.subtract(matched), pendingCount);
    }

    @Transactional
    public Gst2bResponse create(Long userId, Gst2bRequest request) {
        Gst2bEntry e = Gst2bEntry.builder()
                .userId(userId)
                .supplierName(request.supplierName())
                .gstin(request.gstin())
                .invoiceNumber(request.invoiceNumber())
                .invoiceDate(request.invoiceDate())
                .taxableValue(nz(request.taxableValue()))
                .gstAmount(nz(request.gstAmount()))
                .build();
        return Gst2bResponse.from(repository.save(e));
    }

    @Transactional
    public Gst2bResponse setMatched(Long userId, Long id, boolean matched) {
        Gst2bEntry e = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("GST 2B entry", id));
        e.setMatched(matched);
        return Gst2bResponse.from(repository.save(e));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Gst2bEntry e = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("GST 2B entry", id));
        repository.delete(e);
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
