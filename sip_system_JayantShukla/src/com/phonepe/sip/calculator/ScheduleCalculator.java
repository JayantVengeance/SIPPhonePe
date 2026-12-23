package com.phonepe.sip.calculator;

import com.phonepe.sip.model.SipPlan;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

public class ScheduleCalculator {

    public LocalDate nextDateAfter(SipPlan plan, LocalDate currentDueDate) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(currentDueDate, "currentDueDate");

        return switch (plan.getFrequency()) {
            case WEEKLY -> currentDueDate.plusWeeks(1);
            case MONTHLY -> clampToAnchorDay(currentDueDate.plusMonths(1), plan.getAnchorDayOfMonth());
            case QUARTERLY -> clampToAnchorDay(currentDueDate.plusMonths(3), plan.getAnchorDayOfMonth());
        };
    }

    public LocalDate nextDateOnOrAfter(SipPlan plan, LocalDate fromDate) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(fromDate, "fromDate");

        return switch (plan.getFrequency()) {
            case WEEKLY -> {
                int dayDelta = plan.getAnchorDayOfWeek().getValue() - fromDate.getDayOfWeek().getValue();
                if (dayDelta < 0) {
                    dayDelta += 7;
                }
                yield fromDate.plusDays(dayDelta);
            }
            case MONTHLY -> {
                LocalDate candidate = clampToAnchorDay(fromDate, plan.getAnchorDayOfMonth());
                yield candidate.isBefore(fromDate)
                        ? clampToAnchorDay(fromDate.plusMonths(1), plan.getAnchorDayOfMonth())
                        : candidate;
            }
            case QUARTERLY -> {
                LocalDate candidate = plan.getStartDate();
                int quarterStep = 0;
                while (candidate.isBefore(fromDate)) {
                    quarterStep++;
                    candidate = clampToAnchorDay(
                            plan.getStartDate().plusMonths(quarterStep * 3L),
                            plan.getAnchorDayOfMonth()
                    );
                }
                yield candidate;
            }
        };
    }

    private LocalDate clampToAnchorDay(LocalDate targetMonthDate, int anchorDayOfMonth) {
        YearMonth yearMonth = YearMonth.from(targetMonthDate);
        int clampedDay = Math.min(anchorDayOfMonth, yearMonth.lengthOfMonth());
        return yearMonth.atDay(clampedDay);
    }
}
