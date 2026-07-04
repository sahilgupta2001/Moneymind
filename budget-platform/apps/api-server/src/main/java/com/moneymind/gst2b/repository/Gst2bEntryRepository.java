package com.moneymind.gst2b.repository;

import com.moneymind.gst2b.entity.Gst2bEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface Gst2bEntryRepository extends JpaRepository<Gst2bEntry, Long> {
    List<Gst2bEntry> findByUserIdOrderByInvoiceDateDescIdDesc(Long userId);
    Optional<Gst2bEntry> findByIdAndUserId(Long id, Long userId);
}
