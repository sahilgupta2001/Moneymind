package com.moneymind.compliance.service;

import com.moneymind.compliance.dto.ComplianceDueItem;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * India statutory compliance calendar. A static catalog of recurring due dates (GST, TDS, income
 * tax, ROC, payroll) with simple schedule rules; {@link #upcoming(int)} computes the actual dates
 * falling within a window. Read-only — no per-user state yet (entity-type filtering is a later phase).
 */
@Service
public class ComplianceService {

    /** Generates the due dates for an obligation that fall within [start, end]. */
    @FunctionalInterface
    private interface Schedule {
        List<LocalDate> between(LocalDate start, LocalDate end);
    }

    private record Obligation(String key, String title, String category, Schedule schedule) {}

    private final List<Obligation> catalog = List.of(
            new Obligation("gstr1", "GSTR-1 (outward supplies)", "GST", monthly(11)),
            new Obligation("gstr3b", "GSTR-3B (summary return + tax)", "GST", monthly(20)),
            new Obligation("tds_payment", "TDS payment", "TDS", monthly(7)),
            new Obligation("tds_return", "TDS return (24Q/26Q/27Q)", "TDS",
                    multiAnnual(new int[][]{{5, 31}, {7, 31}, {10, 31}, {1, 31}})),
            new Obligation("advance_tax", "Advance tax instalment", "INCOME_TAX",
                    multiAnnual(new int[][]{{6, 15}, {9, 15}, {12, 15}, {3, 15}})),
            new Obligation("itr_nonaudit", "ITR filing (non-audit)", "INCOME_TAX", annual(7, 31)),
            new Obligation("tax_audit", "Tax audit report (3CA/3CB-3CD)", "INCOME_TAX", annual(9, 30)),
            new Obligation("itr_audit", "ITR filing (audit cases)", "INCOME_TAX", annual(10, 31)),
            new Obligation("dir3_kyc", "DIR-3 KYC", "ROC", annual(9, 30)),
            new Obligation("aoc4", "ROC AOC-4 (financial statements)", "ROC", annual(10, 30)),
            new Obligation("mgt7", "ROC MGT-7 (annual return)", "ROC", annual(11, 29)),
            new Obligation("pf_esi", "PF & ESI payment", "PAYROLL", monthly(15))
    );

    /** All statutory due dates in the next {@code days} days, soonest first. */
    public List<ComplianceDueItem> upcoming(int days) {
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(Math.max(1, days));
        List<ComplianceDueItem> items = new ArrayList<>();
        for (Obligation o : catalog) {
            for (LocalDate date : o.schedule().between(today, end)) {
                items.add(new ComplianceDueItem(
                        o.key(), o.title(), o.category(), date, ChronoUnit.DAYS.between(today, date)));
            }
        }
        items.sort(Comparator.comparing(ComplianceDueItem::dueDate).thenComparing(ComplianceDueItem::title));
        return items;
    }

    // --- schedule builders ------------------------------------------------

    /** The given day-of-month, every month in the window. */
    private static Schedule monthly(int day) {
        return (start, end) -> {
            List<LocalDate> out = new ArrayList<>();
            YearMonth ym = YearMonth.from(start);
            YearMonth last = YearMonth.from(end);
            while (!ym.isAfter(last)) {
                LocalDate d = ym.atDay(Math.min(day, ym.lengthOfMonth()));
                if (!d.isBefore(start) && !d.isAfter(end)) {
                    out.add(d);
                }
                ym = ym.plusMonths(1);
            }
            return out;
        };
    }

    /** A single (month, day) once a year. */
    private static Schedule annual(int month, int day) {
        return multiAnnual(new int[][]{{month, day}});
    }

    /** Several (month, day) anchors per year (e.g. quarterly). */
    private static Schedule multiAnnual(int[][] monthDays) {
        return (start, end) -> {
            List<LocalDate> out = new ArrayList<>();
            for (int year = start.getYear(); year <= end.getYear(); year++) {
                for (int[] md : monthDays) {
                    YearMonth ym = YearMonth.of(year, md[0]);
                    LocalDate d = ym.atDay(Math.min(md[1], ym.lengthOfMonth()));
                    if (!d.isBefore(start) && !d.isAfter(end)) {
                        out.add(d);
                    }
                }
            }
            return out;
        };
    }
}
