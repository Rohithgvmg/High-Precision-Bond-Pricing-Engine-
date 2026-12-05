package com.yubi.bondengine.engine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ScheduleGenerator {

    public enum Frequency {
        ANNUAL(1),
        SEMI_ANNUAL(2),
        QUARTERLY(4);

        private final int periodsPerYear;

        Frequency(int periodsPerYear) {
            this.periodsPerYear = periodsPerYear;
        }

        public int getPeriodsPerYear() {
            return periodsPerYear;
        }
    }

    public static class CashFlow {
        private final LocalDate date;
        private final double couponAmount;
        private final double principalAmount;
        private final double totalAmount;

        public CashFlow(LocalDate date, double couponAmount, double principalAmount) {
            this.date = date;
            this.couponAmount = couponAmount;
            this.principalAmount = principalAmount;
            this.totalAmount = couponAmount + principalAmount;
        }

        public LocalDate getDate() { return date; }
        public double getCouponAmount() { return couponAmount; }
        public double getPrincipalAmount() { return principalAmount; }
        public double getTotalAmount() { return totalAmount; }
    }

    public static List<CashFlow> generateSchedule(LocalDate issueDate, LocalDate maturityDate, 
                                                  double faceValue, double couponRate, Frequency frequency) {
        List<CashFlow> schedule = new ArrayList<>();
        int monthsToAdd = 12 / frequency.getPeriodsPerYear();
        
        LocalDate currentDate = maturityDate;
        // Work backwards from maturity date to generate regular payment schedules
        List<LocalDate> paymentDates = new ArrayList<>();
        
        while (currentDate.isAfter(issueDate)) {
            paymentDates.add(0, currentDate);
            currentDate = currentDate.minusMonths(monthsToAdd);
        }

        double couponPerPeriod = (faceValue * couponRate) / frequency.getPeriodsPerYear();
        int totalPeriods = paymentDates.size();

        for (int i = 0; i < totalPeriods; i++) {
            LocalDate date = paymentDates.get(i);
            double principal = (i == totalPeriods - 1) ? faceValue : 0.0;
            schedule.add(new CashFlow(date, couponPerPeriod, principal));
        }

        return schedule;
    }
}