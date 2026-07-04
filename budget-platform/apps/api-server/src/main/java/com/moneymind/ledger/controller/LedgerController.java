package com.moneymind.ledger.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.ledger.dto.BalanceSheetResponse;
import com.moneymind.ledger.dto.LedgerAccountRequest;
import com.moneymind.ledger.dto.LedgerAccountResponse;
import com.moneymind.ledger.dto.ProfitLossResponse;
import com.moneymind.ledger.dto.TrialBalanceResponse;
import com.moneymind.ledger.service.ChartOfAccountsService;
import com.moneymind.ledger.service.FinancialStatementsService;
import com.moneymind.ledger.service.LedgerBackfillService;
import com.moneymind.ledger.service.LedgerBackfillService.BackfillResult;
import com.moneymind.ledger.service.TrialBalanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final TrialBalanceService trialBalanceService;
    private final LedgerBackfillService backfillService;
    private final ChartOfAccountsService chartOfAccountsService;
    private final FinancialStatementsService statementsService;

    @GetMapping("/profit-loss")
    public ResponseEntity<ProfitLossResponse> profitLoss(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate f = from != null ? from : LocalDate.now().withDayOfYear(1);
        LocalDate t = to != null ? to : LocalDate.now();
        return ResponseEntity.ok(statementsService.profitLoss(user.getId(), f, t));
    }

    @GetMapping("/balance-sheet")
    public ResponseEntity<BalanceSheetResponse> balanceSheet(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return ResponseEntity.ok(statementsService.balanceSheet(user.getId(), asOf != null ? asOf : LocalDate.now()));
    }

    @PostMapping("/accounts")
    public ResponseEntity<LedgerAccountResponse> createAccount(
            @AuthenticationPrincipal User user, @Valid @RequestBody LedgerAccountRequest request) {
        var account = chartOfAccountsService.createManual(
                user.getId(), request.name(), request.accountType(), request.groupName());
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
                .body(LedgerAccountResponse.from(account));
    }

    @PostMapping("/backfill")
    public ResponseEntity<BackfillResult> backfill(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(backfillService.backfill(user.getId()));
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<LedgerAccountResponse>> accounts(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(trialBalanceService.listAccounts(user.getId()));
    }

    @GetMapping("/trial-balance")
    public ResponseEntity<TrialBalanceResponse> trialBalance(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return ResponseEntity.ok(trialBalanceService.trialBalance(user.getId(), asOf != null ? asOf : LocalDate.now()));
    }
}
