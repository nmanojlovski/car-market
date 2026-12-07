package com.manojlovski.carmarket.model.enums;

import java.math.BigDecimal;
import java.math.RoundingMode;

public enum Currency {
    EUR(BigDecimal.ONE),
    // The central bank keeps the denar at about 61.5 per euro. Used to compare and sort prices across currencies.
    // The page shows each price in the other currency too, at the same rate (MKD_PER_EUR in frontend/src/constants.js).
    MKD(new BigDecimal("61.5"));

    private final BigDecimal perEuro;

    Currency(BigDecimal perEuro) {
        this.perEuro = perEuro;
    }

    public BigDecimal getPerEuro() {
        return perEuro;
    }

    public BigDecimal toEur(BigDecimal amount) {
        return amount.divide(perEuro, 2, RoundingMode.HALF_UP);
    }
}
