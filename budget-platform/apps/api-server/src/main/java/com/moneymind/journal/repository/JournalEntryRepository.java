package com.moneymind.journal.repository;

import com.moneymind.journal.entity.JournalEntry;
import com.moneymind.journal.entity.JournalSourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    List<JournalEntry> findByUserIdAndSourceTypeAndSourceId(Long userId, JournalSourceType sourceType, Long sourceId);
    List<JournalEntry> findByUserIdOrderByEntryDateDescIdDesc(Long userId);
}
