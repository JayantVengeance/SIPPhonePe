package com.phonepe.sip.model;

import com.phonepe.sip.enums.SipFrequency;
import com.phonepe.sip.enums.SipStatus;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;

public class SipPlan {
    private final String sipId;
    private final String userId;
    private final String fundCode;
    private final SipFrequency frequency;
    private final BigDecimal baseAmount;
    private final BigDecimal stepUpPercent;
    private final LocalDate startDate;
    private final DayOfWeek anchorDayOfWeek;
    private final int anchorDayOfMonth;

    private SipStatus status;
    private LocalDate nextExecutionDate;
    private int completedInstallments;
    private BigDecimal totalInvested;
    private BigDecimal totalUnits;
    private String inFlightPaymentRef;

    public SipPlan(
            String sipId,
            String userId,
            String fundCode,
            SipFrequency frequency,
            BigDecimal baseAmount,
            BigDecimal stepUpPercent,
            LocalDate startDate
    ) {
        this.sipId = requireNonBlank(sipId, "sipId");
        this.userId = requireNonBlank(userId, "userId");
        this.fundCode = requireNonBlank(fundCode, "fundCode");
        this.frequency = Objects.requireNonNull(frequency, "frequency must not be null");

        if (baseAmount == null || baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("baseAmount must be > 0");
        }
        this.baseAmount = baseAmount;

        this.stepUpPercent = (stepUpPercent == null) ? BigDecimal.ZERO : stepUpPercent;
        if (this.stepUpPercent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("stepUpPercent cannot be negative");
        }

        this.startDate = Objects.requireNonNull(startDate, "startDate must not be null");
        this.anchorDayOfWeek = startDate.getDayOfWeek();
        this.anchorDayOfMonth = startDate.getDayOfMonth();

        this.status = SipStatus.ACTIVE;
        this.nextExecutionDate = startDate;
        this.completedInstallments = 0;
        this.totalInvested = BigDecimal.ZERO;
        this.totalUnits = BigDecimal.ZERO;
    }

    public String getSipId() { return sipId; }
    public String getUserId() { return userId; }
    public String getFundCode() { return fundCode; }
    public SipFrequency getFrequency() { return frequency; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getStepUpPercent() { return stepUpPercent; }
    public LocalDate getStartDate() { return startDate; }
    public DayOfWeek getAnchorDayOfWeek() { return anchorDayOfWeek; }
    public int getAnchorDayOfMonth() { return anchorDayOfMonth; }

    public synchronized SipStatus getStatus() { return status; }
    public synchronized void setStatus(SipStatus status) {
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public synchronized LocalDate getNextExecutionDate() { return nextExecutionDate; }
    public synchronized void setNextExecutionDate(LocalDate nextExecutionDate) {
        this.nextExecutionDate = Objects.requireNonNull(nextExecutionDate, "nextExecutionDate must not be null");
    }

    public synchronized int getCompletedInstallments() { return completedInstallments; }
    public synchronized BigDecimal getTotalInvested() { return totalInvested; }
    public synchronized BigDecimal getTotalUnits() { return totalUnits; }

    public synchronized void recordInstallmentSuccess(
            BigDecimal amountPaid,
            BigDecimal unitsAllotted,
            LocalDate updatedNextExecutionDate
    ) {
        this.completedInstallments++;
        this.totalInvested = this.totalInvested.add(amountPaid);
        this.totalUnits = this.totalUnits.add(unitsAllotted);
        if (updatedNextExecutionDate != null) {
            this.nextExecutionDate = updatedNextExecutionDate;
        }
    }

    public synchronized void recordLumpSumSuccess(BigDecimal amountPaid, BigDecimal unitsAllotted) {
        this.totalInvested = this.totalInvested.add(amountPaid);
        this.totalUnits = this.totalUnits.add(unitsAllotted);
    }

    public synchronized boolean hasInFlightPayment() {
        return inFlightPaymentRef != null;
    }

    public synchronized void markPaymentInFlight(String paymentRef) {
        if (this.inFlightPaymentRef != null) {
            throw new IllegalStateException("Payment already in flight for SIP: " + sipId);
        }
        this.inFlightPaymentRef = Objects.requireNonNull(paymentRef, "paymentRef must not be null");
    }

    public synchronized void clearPaymentInFlight(String paymentRef) {
        if (Objects.equals(this.inFlightPaymentRef, paymentRef)) {
            this.inFlightPaymentRef = null;
        }
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
