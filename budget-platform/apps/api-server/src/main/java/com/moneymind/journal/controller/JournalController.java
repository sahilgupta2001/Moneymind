package com.moneymind.journal.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.journal.dto.JournalEntryResponse;
import com.moneymind.journal.dto.ManualJournalRequest;
import com.moneymind.journal.service.JournalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/journal")
@RequiredArgsConstructor
public class JournalController {

    private final JournalService journalService;

    @GetMapping
    public ResponseEntity<List<JournalEntryResponse>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(journalService.list(user.getId()));
    }

    @PostMapping
    public ResponseEntity<JournalEntryResponse> createManual(
            @AuthenticationPrincipal User user, @Valid @RequestBody ManualJournalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(journalService.createManual(user.getId(), request));
    }
}
