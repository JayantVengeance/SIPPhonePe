package com.phonepe.sip.calculator;

import com.phonepe.sip.model.SipPlan;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;

public class InstallmentAmountCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int CURRENCY_SCALE = 2;

    public BigDecimal amountForInstallment(SipPlan plan, int installmentNumberOneBased) {
        Objects.requireNonNull(plan, "plan");
        if (installmentNumberOneBased < 1) {
            throw new IllegalArgumentException("installmentNumberOneBased must be >= 1");
        }

        if (installmentNumberOneBased == 1 || plan.getStepUpPercent().compareTo(BigDecimal.ZERO) == 0) {
            return plan.getBaseAmount().setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal growthRate = plan.getStepUpPercent().divide(HUNDRED, MathContext.DECIMAL64);
        BigDecimal multiplier = BigDecimal.ONE.add(growthRate)
                .pow(installmentNumberOneBased - 1, MathContext.DECIMAL64);

        return plan.getBaseAmount()
                .multiply(multiplier)
                .setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
    }
}
