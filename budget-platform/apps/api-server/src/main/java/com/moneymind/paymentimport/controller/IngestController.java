package com.moneymind.paymentimport.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.paymentimport.dto.ParseMessageRequest;
import com.moneymind.paymentimport.dto.PendingImportResponse;
import com.moneymind.paymentimport.entity.ImportSource;
import com.moneymind.paymentimport.service.PaymentImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Webhook for phone automation apps (MacroDroid/Tasker) to forward payment notifications.
 * Authenticated via the per-user {@code X-API-Key} header (see IngestApiKeyAuthFilter), not JWT.
 */
@RestController
@RequestMapping("/ingest")
@RequiredArgsConstructor
public class IngestController {

    private final PaymentImportService importService;

    @PostMapping("/payment")
    public ResponseEntity<PendingImportResponse> ingest(
            @AuthenticationPrincipal User user, @Valid @RequestBody ParseMessageRequest request) {
        PendingImportResponse staged =
                importService.parseAndStage(user.getId(), request.rawText(), ImportSource.WEBHOOK);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(staged);
    }
}
