package com.phonepe.sip.model;

import com.phonepe.sip.enums.ExecutionStatus;
import com.phonepe.sip.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class ExecutionRecord {
    private final String paymentRef;
    private final String sipId;
    private final PaymentType type;
    private final LocalDate executionDate;
    private final BigDecimal amount;
    private final BigDecimal navAtExecution;
    private final BigDecimal unitsAllotted;
    private final ExecutionStatus status;
    private final String failureReason;

    public ExecutionRecord(
            String paymentRef,
            String sipId,
            PaymentType type,
            LocalDate executionDate,
            BigDecimal amount,
            BigDecimal navAtExecution,
            BigDecimal unitsAllotted,
            ExecutionStatus status,
            String failureReason
    ) {
        this.paymentRef = Objects.requireNonNull(paymentRef, "paymentRef");
        this.sipId = Objects.requireNonNull(sipId, "sipId");
        this.type = Objects.requireNonNull(type, "type");
        this.executionDate = Objects.requireNonNull(executionDate, "executionDate");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.navAtExecution = Objects.requireNonNull(navAtExecution, "navAtExecution");
        this.unitsAllotted = Objects.requireNonNull(unitsAllotted, "unitsAllotted");
        this.status = Objects.requireNonNull(status, "status");
        this.failureReason = failureReason;
    }

    public String getPaymentRef() { return paymentRef; }
    public String getSipId() { return sipId; }
    public PaymentType getType() { return type; }
    public LocalDate getExecutionDate() { return executionDate; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getNavAtExecution() { return navAtExecution; }
    public BigDecimal getUnitsAllotted() { return unitsAllotted; }
    public ExecutionStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
}
