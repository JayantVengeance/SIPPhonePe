package com.phonepe.sip.service;

import com.phonepe.sip.calculator.InstallmentAmountCalculator;
import com.phonepe.sip.enums.PaymentType;
import com.phonepe.sip.enums.SipStatus;
import com.phonepe.sip.model.SipPlan;
import com.phonepe.sip.payment.PaymentCallbackHandler;
import com.phonepe.sip.payment.PaymentGateway;
import com.phonepe.sip.repository.SipRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public class SipExecutionEngine {
    private final SipRepository sipRepository;
    private final InstallmentAmountCalculator amountCalculator;
    private final PaymentGateway paymentGateway;
    private final PaymentCallbackHandler callbackHandler;

    public SipExecutionEngine(
            SipRepository sipRepository,
            InstallmentAmountCalculator amountCalculator,
            PaymentGateway paymentGateway,
            PaymentCallbackHandler callbackHandler
    ) {
        this.sipRepository = Objects.requireNonNull(sipRepository, "sipRepository");
        this.amountCalculator = Objects.requireNonNull(amountCalculator, "amountCalculator");
        this.paymentGateway = Objects.requireNonNull(paymentGateway, "paymentGateway");
        this.callbackHandler = Objects.requireNonNull(callbackHandler, "callbackHandler");
    }

    public void executeDueSips(LocalDate runDate) {
        Objects.requireNonNull(runDate, "runDate");

        for (SipPlan plan : sipRepository.findAll()) {
            BigDecimal installmentAmount;
            String paymentRef;

            synchronized (plan) {
                if (plan.getStatus() != SipStatus.ACTIVE) {
                    continue;
                }
                if (plan.hasInFlightPayment()) {
                    continue;
                }
                if (plan.getNextExecutionDate().isAfter(runDate)) {
                    continue;
                }

                int nextInstallmentNumber = plan.getCompletedInstallments() + 1;
                installmentAmount = amountCalculator.amountForInstallment(plan, nextInstallmentNumber);
                paymentRef = "SIP-" + plan.getSipId() + "-" + runDate + "-" + UUID.randomUUID();
                plan.markPaymentInFlight(paymentRef);
            }

            try {
                paymentGateway.initiatePayment(
                        paymentRef,
                        plan.getSipId(),
                        plan.getUserId(),
                        PaymentType.SIP_INSTALLMENT,
                        runDate,
                        installmentAmount,
                        callbackHandler
                );
            } catch (RuntimeException ex) {
                synchronized (plan) {
                    plan.clearPaymentInFlight(paymentRef);
                }
                throw ex;
            }
        }
    }
}
