package com.phonepe.sip.payment;

import com.phonepe.sip.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface PaymentGateway {
    void initiatePayment(
            String paymentRef,
            String sipId,
            String userId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount,
            PaymentCallbackHandler callbackHandler
    );
}
