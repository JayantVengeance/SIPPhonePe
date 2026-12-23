package com.phonepe.sip.payment;

import com.phonepe.sip.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public class DiceRollPaymentGateway implements PaymentGateway {

    @Override
    public void initiatePayment(
            String paymentRef,
            String sipId,
            String userId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount,
            PaymentCallbackHandler callbackHandler
    ) {
        Objects.requireNonNull(paymentRef, "paymentRef");
        Objects.requireNonNull(sipId, "sipId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(executionDate, "executionDate");
        Objects.requireNonNull(callbackHandler, "callbackHandler");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be > 0");
        }

        int roll = ThreadLocalRandom.current().nextInt(1, 7);
        if (roll % 2 == 0) {
            callbackHandler.onPaymentSuccess(paymentRef, sipId, type, executionDate, amount);
        } else {
            callbackHandler.onPaymentFailure(
                    paymentRef,
                    sipId,
                    type,
                    executionDate,
                    amount,
                    "Simulated gateway decline (die roll=" + roll + ")"
            );
        }
    }
}
