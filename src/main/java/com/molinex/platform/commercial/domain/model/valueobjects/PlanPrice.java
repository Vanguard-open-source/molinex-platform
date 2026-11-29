package com.molinex.platform.commercial.domain.model.valueobjects;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;

public record PlanPrice(BigDecimal amount, String currency, BillingPeriod billingPeriod) {
    public PlanPrice {
        if (currency == null) throw new IllegalArgumentException("validation.plan.price.currency");
        currency = currency.trim().toUpperCase(Locale.ROOT);
        int digits;
        try { digits = Currency.getInstance(currency).getDefaultFractionDigits(); }
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("validation.plan.price.currency"); }
        if (digits < 0 || digits > 4) throw new IllegalArgumentException("validation.plan.price.currency");
        if (billingPeriod == null) throw new IllegalArgumentException("validation.plan.price.period");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("validation.plan.price.amount");
        try {
            amount = amount.setScale(digits, RoundingMode.UNNECESSARY);
            amount.movePointRight(digits).longValueExact();
            if (amount.setScale(4).precision() > 19) throw new ArithmeticException();
        } catch (ArithmeticException ex) { throw new IllegalArgumentException("validation.plan.price.amount"); }
    }
}

