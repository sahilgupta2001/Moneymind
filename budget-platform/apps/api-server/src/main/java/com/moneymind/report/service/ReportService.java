package com.moneymind.report.service;

import com.moneymind.currency.service.ExchangeRateService;
import com.moneymind.report.dto.CategoryAmount;
import com.moneymind.report.dto.StatementResponse;
import com.moneymind.report.dto.TaxEstimateResponse;
import com.moneymind.report.dto.TaxSummaryResponse;
import com.moneymind.report.dto.WalletActivity;
import com.moneymind.transaction.dto.TransactionResponse;
import com.moneymind.transaction.entity.TransactionType;
import com.moneymind.transaction.service.TransactionService;
import com.moneymind.transaction.service.TransactionService.TransactionFilter;
import com.moneymind.wallet.entity.Wallet;
import com.moneymind.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final String UNCATEGORIZED = "Uncategorized";

    private final TransactionService transactionService;
    private final WalletRepository walletRepository;
    private final ExchangeRateService exchangeRateService;

    @Transactional(readOnly = true)
    public StatementResponse statement(Long userId, LocalDate from, LocalDate to) {
        List<TransactionResponse> txns = transactionService.listAll(userId, new TransactionFilter(null, null, null, from, to));
        String base = exchangeRateService.baseCurrency(userId);
        Map<Long, String> walletCurrency = walletCurrencyMap(userId);

        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;
        Map<String, BigDecimal> incomeByCat = new LinkedHashMap<>();
        Map<String, BigDecimal> expenseByCat = new LinkedHashMap<>();
        Map<String, BigDecimal[]> walletFlow = new LinkedHashMap<>(); // name -> [inflow, outflow]

        // Every figure below is in the base currency, so each amount is converted from its wallet's currency first.
        for (TransactionResponse t : txns) {
            String srcCcy = walletCurrency.getOrDefault(t.walletId(), base);
            BigDecimal amountBase = toBase(userId, base, srcCcy, t.amount());
            switch (t.type()) {
                case INCOME -> {
                    totalIncome = totalIncome.add(amountBase);
                    incomeByCat.merge(catName(t), amountBase, BigDecimal::add);
                    addFlow(walletFlow, t.walletName(), amountBase, true);
                }
                case EXPENSE -> {
                    totalExpense = totalExpense.add(amountBase);
                    expenseByCat.merge(catName(t), amountBase, BigDecimal::add);
                    addFlow(walletFlow, t.walletName(), amountBase, false);
                }
                case TRANSFER -> {
                    addFlow(walletFlow, t.walletName(), amountBase, false);   // out of source
                    // Destination is credited in its own currency (toAmount when cross-currency).
                    String destCcy = walletCurrency.getOrDefault(t.toWalletId(), srcCcy);
                    BigDecimal destNative = t.toAmount() != null ? t.toAmount() : t.amount();
                    addFlow(walletFlow, t.toWalletName(), toBase(userId, base, destCcy, destNative), true);
                }
            }
        }

        return new StatementResponse(
                from, to, base,
                totalIncome, totalExpense, totalIncome.subtract(totalExpense),
                txns.size(),
                toCategoryAmounts(incomeByCat),
                toCategoryAmounts(expenseByCat),
                toWalletActivities(walletFlow),
                txns
        );
    }

    @Transactional(readOnly = true)
    public TaxSummaryResponse taxSummary(Long userId, LocalDate from, LocalDate to) {
        List<TransactionResponse> txns = transactionService.listAll(userId, new TransactionFilter(null, null, null, from, to));
        String base = exchangeRateService.baseCurrency(userId);
        Map<Long, String> walletCurrency = walletCurrencyMap(userId);

        Map<String, BigDecimal> bySection = new LinkedHashMap<>();
        BigDecimal gstInput = BigDecimal.ZERO;
        BigDecimal gstOutput = BigDecimal.ZERO;
        BigDecimal bizIncome = BigDecimal.ZERO;
        BigDecimal bizExpense = BigDecimal.ZERO;
        BigDecimal tdsCredit = BigDecimal.ZERO;
        BigDecimal tdsDeducted = BigDecimal.ZERO;

        for (TransactionResponse t : txns) {
            if (t.type() == TransactionType.TRANSFER) {
                continue;
            }
            BigDecimal amountBase = toBase(userId, base, walletCurrency.getOrDefault(t.walletId(), base), t.amount());

            if (t.tdsAmount() != null && t.tdsAmount().signum() > 0) {
                BigDecimal tdsBase = toBase(userId, base, walletCurrency.getOrDefault(t.walletId(), base), t.tdsAmount());
                if (t.type() == TransactionType.INCOME) {
                    tdsCredit = tdsCredit.add(tdsBase);
                } else {
                    tdsDeducted = tdsDeducted.add(tdsBase);
                }
            }

            // Income-tax deductions claimed (typically on expenses, e.g. 80C insurance premium).
            if (t.deductionSection() != null && !t.deductionSection().isBlank()) {
                bySection.merge(t.deductionSection().toUpperCase(), amountBase, BigDecimal::add);
            }
            // GST position — treat tagged amounts as GST-inclusive.
            if (t.gstRate() != null && t.gstRate().signum() > 0) {
                BigDecimal gst = gstComponent(amountBase, t.gstRate());
                if (t.type() == TransactionType.EXPENSE) {
                    gstInput = gstInput.add(gst);
                } else {
                    gstOutput = gstOutput.add(gst);
                }
            }
            // Business vs personal split.
            if (t.businessExpense()) {
                if (t.type() == TransactionType.INCOME) {
                    bizIncome = bizIncome.add(amountBase);
                } else {
                    bizExpense = bizExpense.add(amountBase);
                }
            }
        }

        List<TaxSummaryResponse.DeductionAmount> deductions = bySection.entrySet().stream()
                .map(e -> new TaxSummaryResponse.DeductionAmount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(TaxSummaryResponse.DeductionAmount::total).reversed())
                .toList();
        BigDecimal totalDeductions = bySection.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        return new TaxSummaryResponse(
                from, to, base,
                deductions, totalDeductions,
                gstInput, gstOutput, gstOutput.subtract(gstInput),
                bizIncome, bizExpense, bizIncome.subtract(bizExpense),
                tdsCredit, tdsDeducted);
    }

    /** GST embedded in a GST-inclusive amount: amount * rate / (100 + rate). */
    private static BigDecimal gstComponent(BigDecimal inclusiveAmount, BigDecimal ratePct) {
        return inclusiveAmount.multiply(ratePct)
                .divide(BigDecimal.valueOf(100).add(ratePct), 2, RoundingMode.HALF_UP);
    }

    // --- income-tax estimate (FY 2024-25 / AY 2025-26) -------------------

    /** Per-section deduction caps (₹). Sections not listed are treated as uncapped. */
    private static final Map<String, BigDecimal> DEDUCTION_CAPS = Map.of(
            "80C", BigDecimal.valueOf(150000),
            "80CCC", BigDecimal.valueOf(150000),
            "80CCD1B", BigDecimal.valueOf(50000),
            "80D", BigDecimal.valueOf(25000),
            "80TTA", BigDecimal.valueOf(10000),
            "80TTB", BigDecimal.valueOf(50000),
            "80EEA", BigDecimal.valueOf(150000));

    // {upperBound, rate}. Old regime.
    private static final double[][] OLD_SLABS = {{250000, 0}, {500000, 0.05}, {1000000, 0.20}, {Double.MAX_VALUE, 0.30}};
    // New regime (default) FY 2024-25.
    private static final double[][] NEW_SLABS = {{300000, 0}, {700000, 0.05}, {1000000, 0.10}, {1200000, 0.15}, {1500000, 0.20}, {Double.MAX_VALUE, 0.30}};
    private static final double CESS = 1.04; // 4% health & education cess

    @Transactional(readOnly = true)
    public TaxEstimateResponse taxEstimate(Long userId, LocalDate from, LocalDate to) {
        List<TransactionResponse> txns = transactionService.listAll(userId, new TransactionFilter(null, null, null, from, to));
        String base = exchangeRateService.baseCurrency(userId);
        Map<Long, String> walletCurrency = walletCurrencyMap(userId);

        BigDecimal gross = BigDecimal.ZERO;
        Map<String, BigDecimal> claimedBySection = new LinkedHashMap<>();
        for (TransactionResponse t : txns) {
            BigDecimal amountBase = toBase(userId, base, walletCurrency.getOrDefault(t.walletId(), base), t.amount());
            if (t.type() == TransactionType.INCOME) {
                gross = gross.add(amountBase);
            }
            if (t.type() == TransactionType.EXPENSE && t.deductionSection() != null && !t.deductionSection().isBlank()) {
                claimedBySection.merge(t.deductionSection().toUpperCase(), amountBase, BigDecimal::add);
            }
        }

        List<TaxEstimateResponse.DeductionApplied> applied = new ArrayList<>();
        BigDecimal totalDeductions = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> e : claimedBySection.entrySet()) {
            BigDecimal cap = DEDUCTION_CAPS.get(e.getKey());
            BigDecimal allowed = cap != null ? e.getValue().min(cap) : e.getValue();
            applied.add(new TaxEstimateResponse.DeductionApplied(e.getKey(), e.getValue(), allowed));
            totalDeductions = totalDeductions.add(allowed);
        }

        BigDecimal taxableOld = gross.subtract(totalDeductions).max(BigDecimal.ZERO);
        BigDecimal taxOld = computeTax(taxableOld, OLD_SLABS, 500000); // 87A rebate up to ₹5L
        BigDecimal taxableNew = gross;                                 // new regime disallows these deductions
        BigDecimal taxNew = computeTax(taxableNew, NEW_SLABS, 700000); // 87A rebate up to ₹7L

        boolean oldWins = taxOld.compareTo(taxNew) <= 0;
        return new TaxEstimateResponse(
                from, to, base, gross,
                applied, totalDeductions, taxableOld, taxOld,
                taxableNew, taxNew,
                oldWins ? "OLD" : "NEW",
                oldWins ? taxOld : taxNew,
                taxOld.subtract(taxNew).abs());
    }

    /** Progressive tax with 87A rebate (zero below the threshold) and 4% cess; rounded to whole units. */
    private static BigDecimal computeTax(BigDecimal taxableBd, double[][] slabs, double rebateThreshold) {
        double taxable = taxableBd.doubleValue();
        if (taxable <= rebateThreshold) {
            return BigDecimal.ZERO;
        }
        double tax = 0, lower = 0;
        for (double[] slab : slabs) {
            double upper = slab[0], rate = slab[1];
            if (taxable <= lower) {
                break;
            }
            tax += (Math.min(taxable, upper) - lower) * rate;
            lower = upper;
        }
        return BigDecimal.valueOf(Math.round(tax * CESS));
    }

    @Transactional(readOnly = true)
    public String transactionsCsv(Long userId, LocalDate from, LocalDate to) {
        List<TransactionResponse> txns = transactionService.listAll(userId, new TransactionFilter(null, null, null, from, to));
        Map<Long, String> walletCurrency = walletCurrencyMap(userId);
        StringBuilder sb = new StringBuilder();
        // Amounts stay in each transaction's native wallet currency; the Currency column makes that explicit.
        sb.append("Date,Type,Category,Wallet,To Wallet,Description,Amount,Currency\n");
        for (TransactionResponse t : txns) {
            sb.append(cell(t.occurredOn().toString())).append(',')
                    .append(cell(t.type().name())).append(',')
                    .append(cell(t.categoryName())).append(',')
                    .append(cell(t.walletName())).append(',')
                    .append(cell(t.toWalletName())).append(',')
                    .append(cell(t.description())).append(',')
                    .append(cell(t.amount().toPlainString())).append(',')
                    .append(cell(walletCurrency.get(t.walletId())))
                    .append('\n');
        }
        return sb.toString();
    }

    /**
     * Tally-importable XML of vouchers for the period: INCOME → Receipt, EXPENSE → Payment,
     * TRANSFER → Contra. Amounts are in each transaction's native wallet currency (Tally is
     * single-currency per company). Wallet names become bank/cash ledgers; category names become
     * income/expense ledgers — create any missing ledgers in Tally on import.
     */
    @Transactional(readOnly = true)
    public String tallyXml(Long userId, LocalDate from, LocalDate to) {
        List<TransactionResponse> txns = transactionService.listAll(userId, new TransactionFilter(null, null, null, from, to));
        StringBuilder sb = new StringBuilder();
        sb.append("<ENVELOPE>\n<HEADER><TALLYREQUEST>Import Data</TALLYREQUEST></HEADER>\n<BODY>\n")
                .append("<IMPORTDATA>\n<REQUESTDESC><REPORTNAME>Vouchers</REPORTNAME></REQUESTDESC>\n")
                .append("<REQUESTDATA>\n");

        for (TransactionResponse t : txns) {
            String date = t.occurredOn().toString().replace("-", "");
            String narration = t.description() != null ? t.description()
                    : (t.categoryName() != null ? t.categoryName() : t.type().name());
            String vchType = switch (t.type()) {
                case INCOME -> "Receipt";
                case EXPENSE -> "Payment";
                case TRANSFER -> "Contra";
            };
            sb.append("<TALLYMESSAGE xmlns:UDF=\"TallyUDF\">\n")
                    .append("<VOUCHER VCHTYPE=\"").append(vchType).append("\" ACTION=\"Create\">\n")
                    .append("<DATE>").append(date).append("</DATE>\n")
                    .append("<VOUCHERTYPENAME>").append(vchType).append("</VOUCHERTYPENAME>\n")
                    .append("<NARRATION>").append(xml(narration)).append("</NARRATION>\n");

            String wallet = t.walletName() != null ? t.walletName() : "Bank";
            switch (t.type()) {
                case INCOME -> {
                    String income = t.categoryName() != null ? t.categoryName() : "Income";
                    sb.append(ledgerEntry(wallet, true, t.amount()));   // Dr bank
                    sb.append(ledgerEntry(income, false, t.amount()));  // Cr income
                }
                case EXPENSE -> {
                    String expense = t.categoryName() != null ? t.categoryName() : "Indirect Expenses";
                    sb.append(ledgerEntry(expense, true, t.amount()));  // Dr expense
                    sb.append(ledgerEntry(wallet, false, t.amount()));  // Cr bank
                }
                case TRANSFER -> {
                    String dest = t.toWalletName() != null ? t.toWalletName() : "Bank";
                    BigDecimal destAmount = t.toAmount() != null ? t.toAmount() : t.amount();
                    sb.append(ledgerEntry(dest, true, destAmount));     // Dr destination
                    sb.append(ledgerEntry(wallet, false, t.amount()));  // Cr source
                }
            }
            sb.append("</VOUCHER>\n</TALLYMESSAGE>\n");
        }

        sb.append("</REQUESTDATA>\n</IMPORTDATA>\n</BODY>\n</ENVELOPE>\n");
        return sb.toString();
    }

    /** A Tally ledger line. Tally convention: debit amounts are negative (ISDEEMEDPOSITIVE Yes). */
    private static String ledgerEntry(String ledger, boolean debit, BigDecimal amount) {
        String amt = (debit ? "-" : "") + amount.toPlainString();
        return "<ALLLEDGERENTRIES.LIST>\n"
                + "<LEDGERNAME>" + xml(ledger) + "</LEDGERNAME>\n"
                + "<ISDEEMEDPOSITIVE>" + (debit ? "Yes" : "No") + "</ISDEEMEDPOSITIVE>\n"
                + "<AMOUNT>" + amt + "</AMOUNT>\n"
                + "</ALLLEDGERENTRIES.LIST>\n";
    }

    private static String xml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private Map<Long, String> walletCurrencyMap(Long userId) {
        Map<Long, String> map = new HashMap<>();
        for (Wallet w : walletRepository.findByUserIdOrderByCreatedAtAsc(userId)) {
            map.put(w.getId(), w.getCurrency());
        }
        return map;
    }

    /** Converts to base; if no rate path exists the raw amount is kept (better than dropping the figure). */
    private BigDecimal toBase(Long userId, String base, String currency, BigDecimal amount) {
        return exchangeRateService.tryConvert(userId, amount, currency, base).orElse(amount);
    }

    private static String catName(TransactionResponse t) {
        return t.categoryName() != null ? t.categoryName() : UNCATEGORIZED;
    }

    private static void addFlow(Map<String, BigDecimal[]> flow, String wallet, BigDecimal amount, boolean inflow) {
        if (wallet == null) {
            return;
        }
        BigDecimal[] f = flow.computeIfAbsent(wallet, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        if (inflow) {
            f[0] = f[0].add(amount);
        } else {
            f[1] = f[1].add(amount);
        }
    }

    private static List<CategoryAmount> toCategoryAmounts(Map<String, BigDecimal> map) {
        return map.entrySet().stream()
                .map(e -> new CategoryAmount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(CategoryAmount::total).reversed())
                .toList();
    }

    private static List<WalletActivity> toWalletActivities(Map<String, BigDecimal[]> flow) {
        List<WalletActivity> out = new ArrayList<>();
        flow.forEach((name, f) -> out.add(new WalletActivity(name, f[0], f[1], f[0].subtract(f[1]))));
        out.sort(Comparator.comparing(WalletActivity::walletName));
        return out;
    }

    /** RFC-4180-ish CSV cell: quote when the value contains a comma, quote, or newline. */
    private static String cell(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }
}
