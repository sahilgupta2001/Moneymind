package com.moneymind.report.controller;

import com.moneymind.auth.entity.User;
import com.moneymind.report.dto.StatementResponse;
import com.moneymind.report.dto.TaxEstimateResponse;
import com.moneymind.report.dto.TaxSummaryResponse;
import com.moneymind.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/statement")
    public ResponseEntity<StatementResponse> statement(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        return ResponseEntity.ok(reportService.statement(user.getId(), range[0], range[1]));
    }

    @GetMapping("/tax-summary")
    public ResponseEntity<TaxSummaryResponse> taxSummary(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        return ResponseEntity.ok(reportService.taxSummary(user.getId(), range[0], range[1]));
    }

    @GetMapping("/tax-estimate")
    public ResponseEntity<TaxEstimateResponse> taxEstimate(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        return ResponseEntity.ok(reportService.taxEstimate(user.getId(), range[0], range[1]));
    }

    @GetMapping(value = "/transactions.csv", produces = "text/csv")
    public ResponseEntity<String> transactionsCsv(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        String csv = reportService.transactionsCsv(user.getId(), range[0], range[1]);
        String filename = "transactions_" + range[0] + "_" + range[1] + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping(value = "/tally.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> tallyXml(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = defaultRange(from, to);
        String xml = reportService.tallyXml(user.getId(), range[0], range[1]);
        String filename = "tally_" + range[0] + "_" + range[1] + ".xml";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_XML)
                .body(xml);
    }

    private static LocalDate[] defaultRange(LocalDate from, LocalDate to) {
        YearMonth now = YearMonth.now();
        return new LocalDate[]{
                from != null ? from : now.atDay(1),
                to != null ? to : now.atEndOfMonth()
        };
    }
}
