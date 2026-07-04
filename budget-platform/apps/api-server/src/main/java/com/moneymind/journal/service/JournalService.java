package com.moneymind.journal.service;

import com.moneymind.apiserver.exception.BusinessException;
import com.moneymind.journal.dto.JournalEntryResponse;
import com.moneymind.journal.dto.ManualJournalRequest;
import com.moneymind.journal.entity.JournalEntry;
import com.moneymind.journal.entity.JournalLine;
import com.moneymind.journal.entity.JournalSourceType;
import com.moneymind.journal.repository.JournalEntryRepository;
import com.moneymind.journal.repository.JournalLineRepository;
import com.moneymind.ledger.entity.LedgerAccount;
import com.moneymind.ledger.repository.LedgerAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JournalService {

    private final JournalEntryRepository entryRepository;
    private final JournalLineRepository lineRepository;
    private final LedgerAccountRepository accountRepository;

    @Transactional
    public JournalEntryResponse createManual(Long userId, ManualJournalRequest request) {
        List<ManualJournalRequest.Line> lines = request.lines();
        if (lines.size() < 2) {
            throw new BusinessException("A journal entry needs at least two lines", HttpStatus.BAD_REQUEST);
        }
        BigDecimal totalDebit = BigDecimal.ZERO;
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (ManualJournalRequest.Line l : lines) {
            BigDecimal d = l.debit() != null ? l.debit() : BigDecimal.ZERO;
            BigDecimal c = l.credit() != null ? l.credit() : BigDecimal.ZERO;
            if (d.signum() < 0 || c.signum() < 0) {
                throw new BusinessException("Amounts cannot be negative", HttpStatus.BAD_REQUEST);
            }
            if (d.signum() > 0 && c.signum() > 0) {
                throw new BusinessException("A line is either a debit or a credit, not both", HttpStatus.BAD_REQUEST);
            }
            if (d.signum() == 0 && c.signum() == 0) {
                throw new BusinessException("Each line needs a debit or a credit amount", HttpStatus.BAD_REQUEST);
            }
            // Account must belong to the user.
            accountRepository.findById(l.accountId())
                    .filter(a -> a.getUserId().equals(userId))
                    .orElseThrow(() -> new BusinessException("Unknown account", HttpStatus.BAD_REQUEST));
            totalDebit = totalDebit.add(d);
            totalCredit = totalCredit.add(c);
        }
        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new BusinessException(
                    "Entry is not balanced — debits (" + totalDebit + ") must equal credits (" + totalCredit + ")",
                    HttpStatus.BAD_REQUEST);
        }
        if (totalDebit.signum() == 0) {
            throw new BusinessException("Entry total cannot be zero", HttpStatus.BAD_REQUEST);
        }

        JournalEntry entry = entryRepository.save(JournalEntry.builder()
                .userId(userId)
                .entryDate(request.entryDate())
                .narration(request.narration())
                .sourceType(JournalSourceType.MANUAL)
                .build());
        for (ManualJournalRequest.Line l : lines) {
            lineRepository.save(JournalLine.builder()
                    .entryId(entry.getId())
                    .accountId(l.accountId())
                    .debit(l.debit() != null ? l.debit() : BigDecimal.ZERO)
                    .credit(l.credit() != null ? l.credit() : BigDecimal.ZERO)
                    .build());
        }
        return toResponse(userId, List.of(entry)).get(0);
    }

    @Transactional(readOnly = true)
    public List<JournalEntryResponse> list(Long userId) {
        List<JournalEntry> entries = entryRepository.findByUserIdOrderByEntryDateDescIdDesc(userId);
        if (entries.size() > 200) {
            entries = entries.subList(0, 200);
        }
        return toResponse(userId, entries);
    }

    private List<JournalEntryResponse> toResponse(Long userId, List<JournalEntry> entries) {
        if (entries.isEmpty()) {
            return List.of();
        }
        Map<Long, String> accountNames = new HashMap<>();
        accountRepository.findByUserIdOrderByAccountTypeAscNameAsc(userId)
                .forEach(a -> accountNames.put(a.getId(), a.getName()));

        Map<Long, List<JournalLine>> linesByEntry = new HashMap<>();
        for (JournalLine l : lineRepository.findByEntryIdIn(entries.stream().map(JournalEntry::getId).toList())) {
            linesByEntry.computeIfAbsent(l.getEntryId(), k -> new ArrayList<>()).add(l);
        }

        List<JournalEntryResponse> out = new ArrayList<>();
        for (JournalEntry e : entries) {
            List<JournalEntryResponse.LineResponse> lineResponses = linesByEntry
                    .getOrDefault(e.getId(), List.of()).stream()
                    .map(l -> new JournalEntryResponse.LineResponse(
                            l.getAccountId(), accountNames.getOrDefault(l.getAccountId(), "—"),
                            l.getDebit(), l.getCredit()))
                    .toList();
            out.add(new JournalEntryResponse(
                    e.getId(), e.getEntryDate(), e.getNarration(), e.getSourceType().name(), lineResponses));
        }
        return out;
    }
}
