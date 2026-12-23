package com.phonepe.sip.payment;

import com.phonepe.sip.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface PaymentCallbackHandler {
    void onPaymentSuccess(
            String paymentRef,
            String sipId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount
    );

    void onPaymentFailure(
            String paymentRef,
            String sipId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount,
            String reason
    );
}
