package com.yubi.bondengine.engine;

import com.yubi.bondengine.engine.DayCountEngine.Convention;
import com.yubi.bondengine.engine.ScheduleGenerator.CashFlow;
import com.yubi.bondengine.engine.ScheduleGenerator.Frequency;

import java.time.LocalDate;
import java.util.List;

public class PricingEngine {

    public static class PricingResult {
        private final double dirtyPrice;
        private final double accruedInterest;
        private final double cleanPrice;

        public PricingResult(double dirtyPrice, double accruedInterest, double cleanPrice) {
            this.dirtyPrice = dirtyPrice;
            this.accruedInterest = accruedInterest;
            this.cleanPrice = cleanPrice;
        }

        public double getDirtyPrice() { return dirtyPrice; }
        public double getAccruedInterest() { return accruedInterest; }
        public double getCleanPrice() { return cleanPrice; }
    }

    public static PricingResult calculatePrice(LocalDate issueDate, LocalDate settlementDate,
                                               List<CashFlow> schedule, YieldCurveEngine yieldCurve,
                                               Convention convention, Frequency frequency,
                                               double faceValue, double couponRate) {
        double dirtyPrice = 0.0;
        LocalDate previousCouponDate = issueDate;

        // 1. Discount all future cash flows occurring after the settlement date
        for (CashFlow cf : schedule) {
            if (!cf.getDate().isAfter(settlementDate)) {
                // Keep track of the most recent coupon date on or before settlement
                previousCouponDate = cf.getDate();
                continue;
            }

            double timeInYears = DayCountEngine.yearFraction(settlementDate, cf.getDate(), convention);
            double discountFactor = yieldCurve.getDiscountFactor(timeInYears);
            dirtyPrice += cf.getTotalAmount() * discountFactor;
        }

        // 2. Calculate Accrued Interest from the previous coupon date up to settlementDate
        double accruedFraction = DayCountEngine.yearFraction(previousCouponDate, settlementDate, convention);
        double accruedInterest = faceValue * couponRate * accruedFraction;

        // 3. Clean Price = Dirty Price - Accrued Interest
        double cleanPrice = dirtyPrice - accruedInterest;

        return new PricingResult(dirtyPrice, accruedInterest, cleanPrice);
    }
}