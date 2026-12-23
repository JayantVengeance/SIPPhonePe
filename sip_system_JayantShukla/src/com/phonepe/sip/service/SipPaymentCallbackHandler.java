package com.phonepe.sip.service;

import com.phonepe.sip.calculator.ScheduleCalculator;
import com.phonepe.sip.enums.ExecutionStatus;
import com.phonepe.sip.enums.PaymentType;
import com.phonepe.sip.enums.SipStatus;
import com.phonepe.sip.model.ExecutionRecord;
import com.phonepe.sip.model.MutualFund;
import com.phonepe.sip.model.SipPlan;
import com.phonepe.sip.payment.PaymentCallbackHandler;
import com.phonepe.sip.repository.ExecutionRepository;
import com.phonepe.sip.repository.MutualFundRepository;
import com.phonepe.sip.repository.SipRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

public class SipPaymentCallbackHandler implements PaymentCallbackHandler {
    private static final int UNIT_SCALE = 6;

    private final MutualFundRepository fundRepository;
    private final SipRepository sipRepository;
    private final ExecutionRepository executionRepository;
    private final ScheduleCalculator scheduleCalculator;

    public SipPaymentCallbackHandler(
            MutualFundRepository fundRepository,
            SipRepository sipRepository,
            ExecutionRepository executionRepository,
            ScheduleCalculator scheduleCalculator
    ) {
        this.fundRepository = Objects.requireNonNull(fundRepository, "fundRepository");
        this.sipRepository = Objects.requireNonNull(sipRepository, "sipRepository");
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.scheduleCalculator = Objects.requireNonNull(scheduleCalculator, "scheduleCalculator");
    }

    @Override
    public void onPaymentSuccess(
            String paymentRef,
            String sipId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount
    ) {
        SipPlan plan = sipRepository.findById(sipId)
                .orElseThrow(() -> new IllegalArgumentException("SIP not found for callback: " + sipId));
        MutualFund fund = fundRepository.findByCode(plan.getFundCode())
                .orElseThrow(() -> new IllegalStateException("Mutual fund missing for SIP: " + sipId));

        synchronized (plan) {
            try {
                BigDecimal latestNav = fund.getCurrentNav();
                BigDecimal unitsAllotted = amount.divide(latestNav, UNIT_SCALE, RoundingMode.HALF_UP);

                if (type == PaymentType.LUMP_SUM) {
                    plan.recordLumpSumSuccess(amount, unitsAllotted);
                    plan.setStatus(SipStatus.ACTIVE);
                    LocalDate alignedNextDate = scheduleCalculator.nextDateOnOrAfter(plan, executionDate);
                    plan.setNextExecutionDate(alignedNextDate);
                } else {
                    LocalDate scheduledDueDate = plan.getNextExecutionDate();
                    LocalDate nextDueDate = scheduleCalculator.nextDateAfter(plan, scheduledDueDate);
                    while (!nextDueDate.isAfter(executionDate)) {
                        nextDueDate = scheduleCalculator.nextDateAfter(plan, nextDueDate);
                    }
                    plan.recordInstallmentSuccess(amount, unitsAllotted, nextDueDate);
                }

                executionRepository.save(new ExecutionRecord(
                        paymentRef,
                        plan.getSipId(),
                        type,
                        executionDate,
                        amount,
                        latestNav,
                        unitsAllotted,
                        ExecutionStatus.SUCCESS,
                        null
                ));
            } finally {
                plan.clearPaymentInFlight(paymentRef);
            }
        }
    }

    @Override
    public void onPaymentFailure(
            String paymentRef,
            String sipId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount,
            String reason
    ) {
        SipPlan plan = sipRepository.findById(sipId)
                .orElseThrow(() -> new IllegalArgumentException("SIP not found for callback: " + sipId));
        MutualFund fund = fundRepository.findByCode(plan.getFundCode())
                .orElseThrow(() -> new IllegalStateException("Mutual fund missing for SIP: " + sipId));

        synchronized (plan) {
            try {
                executionRepository.save(new ExecutionRecord(
                        paymentRef,
                        plan.getSipId(),
                        type,
                        executionDate,
                        amount,
                        fund.getCurrentNav(),
                        BigDecimal.ZERO.setScale(UNIT_SCALE, RoundingMode.HALF_UP),
                        ExecutionStatus.FAILED,
                        reason
                ));
            } finally {
                plan.clearPaymentInFlight(paymentRef);
            }
        }
    }
}
