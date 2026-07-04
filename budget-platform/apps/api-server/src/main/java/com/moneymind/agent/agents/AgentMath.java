package com.moneymind.agent.agents;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Small shared numeric/formatting helpers for the agents, so each one stays focused on logic. */
final class AgentMath {

    private AgentMath() {
    }

    static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    static String money(BigDecimal v) {
        return String.format("%,.2f", nz(v).doubleValue());
    }

    /** part/whole as a percentage, 0 when whole is non-positive. */
    static BigDecimal pct(BigDecimal part, BigDecimal whole) {
        BigDecimal w = nz(whole);
        if (w.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return nz(part).multiply(BigDecimal.valueOf(100)).divide(w, 1, RoundingMode.HALF_UP);
    }

    static String pctStr(BigDecimal part, BigDecimal whole) {
        return pct(part, whole).toPlainString() + "%";
    }
}
