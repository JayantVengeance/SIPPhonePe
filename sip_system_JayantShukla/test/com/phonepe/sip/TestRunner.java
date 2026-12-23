package com.phonepe.sip;

import com.phonepe.sip.calculator.InstallmentAmountCalculator;
import com.phonepe.sip.calculator.ScheduleCalculator;
import com.phonepe.sip.enums.ExecutionStatus;
import com.phonepe.sip.enums.PaymentType;
import com.phonepe.sip.enums.SipFrequency;
import com.phonepe.sip.enums.SipStatus;
import com.phonepe.sip.model.ExecutionRecord;
import com.phonepe.sip.model.MutualFund;
import com.phonepe.sip.model.SipPlan;
import com.phonepe.sip.payment.PaymentCallbackHandler;
import com.phonepe.sip.payment.PaymentGateway;
import com.phonepe.sip.repository.ExecutionRepository;
import com.phonepe.sip.repository.InMemoryExecutionRepository;
import com.phonepe.sip.repository.InMemoryMutualFundRepository;
import com.phonepe.sip.repository.InMemorySipRepository;
import com.phonepe.sip.repository.MutualFundRepository;
import com.phonepe.sip.repository.SipRepository;
import com.phonepe.sip.service.SipExecutionEngine;
import com.phonepe.sip.service.SipPaymentCallbackHandler;
import com.phonepe.sip.service.SipService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public class TestRunner {

    public static void main(String[] args) throws Exception {
        testCatalogAndStepUpAndSchedule();
        testNegativeValidations();
        testEndToEndFlowsAndConcurrency();
        System.out.println("ALL ASSERTION TESTS PASSED!");
    }

    private static void testCatalogAndStepUpAndSchedule() {
        MutualFundRepository fundRepo = new InMemoryMutualFundRepository();
        SipRepository sipRepo = new InMemorySipRepository();
        ExecutionRepository execRepo = new InMemoryExecutionRepository();
        ScheduleCalculator scheduleCalc = new ScheduleCalculator();
        InstallmentAmountCalculator amountCalc = new InstallmentAmountCalculator();
        StubGateway gateway = new StubGateway();
        PaymentCallbackHandler cb = new SipPaymentCallbackHandler(fundRepo, sipRepo, execRepo, scheduleCalc);
        SipService service = new SipService(fundRepo, sipRepo, execRepo, gateway, cb);

        fundRepo.save(new MutualFund("MF_EQ", "Alpha Equity Growth", "EQUITY", new BigDecimal("50.00")));
        fundRepo.save(new MutualFund("MF_DB", "Safe Debt Liquid", "DEBT", new BigDecimal("100.00")));

        assert service.listAllFunds().size() == 2;
        assert service.searchAndFilterFunds("growth", "EQUITY").size() == 1;

        SipPlan jan31 = new SipPlan("S_JAN31", "U1", "MF_EQ", SipFrequency.MONTHLY,
                new BigDecimal("1000.00"), new BigDecimal("10"), LocalDate.of(2026, 1, 31));
        LocalDate feb = scheduleCalc.nextDateAfter(jan31, LocalDate.of(2026, 1, 31));
        assert feb.equals(LocalDate.of(2026, 2, 28)) : "Expected Feb 28, got " + feb;
        LocalDate mar = scheduleCalc.nextDateAfter(jan31, feb);
        assert mar.equals(LocalDate.of(2026, 3, 31)) : "Expected Mar 31, got " + mar;

        assert amountCalc.amountForInstallment(jan31, 1).compareTo(new BigDecimal("1000.00")) == 0;
        assert amountCalc.amountForInstallment(jan31, 2).compareTo(new BigDecimal("1100.00")) == 0;
    }

    private static void testNegativeValidations() {
        MutualFundRepository fundRepo = new InMemoryMutualFundRepository();
        SipRepository sipRepo = new InMemorySipRepository();
        ExecutionRepository execRepo = new InMemoryExecutionRepository();
        ScheduleCalculator scheduleCalc = new ScheduleCalculator();
        StubGateway gateway = new StubGateway();
        PaymentCallbackHandler cb = new SipPaymentCallbackHandler(fundRepo, sipRepo, execRepo, scheduleCalc);
        SipService service = new SipService(fundRepo, sipRepo, execRepo, gateway, cb);

        fundRepo.save(new MutualFund("MF_EQ", "Alpha Equity", "EQUITY", new BigDecimal("50.00")));
        service.createSip("S1", "U1", "MF_EQ", SipFrequency.MONTHLY,
                new BigDecimal("1000"), BigDecimal.ZERO, LocalDate.of(2026, 1, 10));

        assertThrows(() -> service.createSip("S1", "U1", "MF_EQ", SipFrequency.MONTHLY,
                new BigDecimal("1000"), BigDecimal.ZERO, LocalDate.of(2026, 1, 10)), IllegalArgumentException.class);
        assertThrows(() -> service.createSip("S2", "U1", "BAD_FUND", SipFrequency.MONTHLY,
                new BigDecimal("1000"), BigDecimal.ZERO, LocalDate.of(2026, 1, 10)), IllegalArgumentException.class);
        assertThrows(() -> service.payLumpSum("S1", BigDecimal.ZERO, LocalDate.of(2026, 1, 15)), IllegalArgumentException.class);

        service.stopSip("S1");
        assertThrows(() -> service.pauseSip("S1"), IllegalStateException.class);
        assertThrows(() -> service.unpauseSip("S1"), IllegalStateException.class);
    }

    private static void testEndToEndFlowsAndConcurrency() throws Exception {
        MutualFundRepository fundRepo = new InMemoryMutualFundRepository();
        SipRepository sipRepo = new InMemorySipRepository();
        ExecutionRepository execRepo = new InMemoryExecutionRepository();
        ScheduleCalculator scheduleCalc = new ScheduleCalculator();
        InstallmentAmountCalculator amountCalc = new InstallmentAmountCalculator();
        StubGateway gateway = new StubGateway();
        PaymentCallbackHandler cb = new SipPaymentCallbackHandler(fundRepo, sipRepo, execRepo, scheduleCalc);
        SipService service = new SipService(fundRepo, sipRepo, execRepo, gateway, cb);
        SipExecutionEngine engine = new SipExecutionEngine(sipRepo, amountCalc, gateway, cb);

        fundRepo.save(new MutualFund("MF_EQ", "Alpha Equity", "EQUITY", new BigDecimal("50.00")));
        service.createSip("S1", "U1", "MF_EQ", SipFrequency.MONTHLY,
                new BigDecimal("1000.00"), BigDecimal.ZERO, LocalDate.of(2026, 1, 10));

        // Failure case
        gateway.setNextOutcome(false);
        engine.executeDueSips(LocalDate.of(2026, 1, 10));
        SipPlan plan = sipRepo.findById("S1").orElseThrow();
        assert plan.getCompletedInstallments() == 0;
        assert plan.getNextExecutionDate().equals(LocalDate.of(2026, 1, 10));
        List<ExecutionRecord> hist = service.getExecutionHistory("S1");
        assert hist.size() == 1 && hist.get(0).getStatus() == ExecutionStatus.FAILED;

        // Success + NAV change + pause/unpause
        gateway.setNextOutcome(true);
        engine.executeDueSips(LocalDate.of(2026, 1, 10));
        assert plan.getCompletedInstallments() == 1;
        assert plan.getTotalUnits().compareTo(new BigDecimal("20.000000")) == 0;

        service.pauseSip("S1");
        fundRepo.findByCode("MF_EQ").orElseThrow().updateNav(new BigDecimal("40.00"));
        engine.executeDueSips(LocalDate.of(2026, 2, 10));
        assert plan.getCompletedInstallments() == 1;

        service.unpauseSip("S1");
        engine.executeDueSips(LocalDate.of(2026, 2, 10));
        assert plan.getCompletedInstallments() == 2;
        assert plan.getTotalUnits().compareTo(new BigDecimal("45.000000")) == 0;

        // Stop + Lump Sum reinstatement
        service.stopSip("S1");
        assert plan.getStatus() == SipStatus.STOPPED;
        service.payLumpSum("S1", new BigDecimal("2000.00"), LocalDate.of(2026, 2, 20));
        assert plan.getStatus() == SipStatus.ACTIVE;
        assert plan.getTotalUnits().compareTo(new BigDecimal("95.000000")) == 0;

        // Concurrent runs
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            Callable<Void> task = () -> {
                engine.executeDueSips(LocalDate.of(2026, 3, 10));
                return null;
            };
            for (Future<Void> f : pool.invokeAll(List.of(task, task, task, task))) {
                f.get();
            }
        } finally {
            pool.shutdown();
        }
        assert plan.getCompletedInstallments() <= 3;
    }

    private static void assertThrows(Runnable action, Class<? extends Throwable> expected) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + expected.getName() + " but got " + t.getClass().getName(), t);
        }
        throw new AssertionError("Expected " + expected.getName() + " to be thrown");
    }

    private static class StubGateway implements PaymentGateway {
        private final AtomicBoolean succeed = new AtomicBoolean(true);

        void setNextOutcome(boolean success) {
            succeed.set(success);
        }

        @Override
        public void initiatePayment(
                String paymentRef, String sipId, String userId, PaymentType type,
                LocalDate executionDate, BigDecimal amount, PaymentCallbackHandler callbackHandler
        ) {
            if (succeed.get()) {
                callbackHandler.onPaymentSuccess(paymentRef, sipId, type, executionDate, amount);
            } else {
                callbackHandler.onPaymentFailure(paymentRef, sipId, type, executionDate, amount, "Stub decline");
            }
        }
    }
}