package com.yubi.bondengine.engine;

import com.yubi.bondengine.engine.DayCountEngine.Convention;
import com.yubi.bondengine.engine.ScheduleGenerator.CashFlow;

import java.time.LocalDate;
import java.util.List;

public class RiskMetricsEngine {

    public static class RiskMetricsResult {
        private final double macaulayDuration;
        private final double modifiedDuration;
        private final double convexity;

        public RiskMetricsResult(double macaulayDuration, double modifiedDuration, double convexity) {
            this.macaulayDuration = macaulayDuration;
            this.modifiedDuration = modifiedDuration;
            this.convexity = convexity;
        }

        public double getMacaulayDuration() { return macaulayDuration; }
        public double getModifiedDuration() { return modifiedDuration; }
        public double getConvexity() { return convexity; }
    }

    public static RiskMetricsResult calculateRiskMetrics(LocalDate settlementDate, List<CashFlow> schedule,
                                                         YieldCurveEngine yieldCurve, Convention convention,
                                                         double dirtyPrice, double currentYield) {
        double weightedTimeSum = 0.0;
        double convexitySum = 0.0;

        for (CashFlow cf : schedule) {
            if (!cf.getDate().isAfter(settlementDate)) continue;

            double t = DayCountEngine.yearFraction(settlementDate, cf.getDate(), convention);
            double df = yieldCurve.getDiscountFactor(t);
            double pv = cf.getTotalAmount() * df;

            // Macaulay term: t * Present Value
            weightedTimeSum += t * pv;

            // Convexity term: t * (t + 1) * Present Value
            convexitySum += t * (t + 1.0) * pv;
        }

        // 1. Macaulay Duration = Sum(t * PV) / Dirty Price
        double macaulayDuration = (dirtyPrice > 0) ? weightedTimeSum / dirtyPrice : 0.0;

        // 2. Modified Duration = Macaulay Duration / (1 + yield / periods_per_year)
        // Assuming annual compounding representation for simplicity
        double modifiedDuration = macaulayDuration / (1.0 + currentYield);

        // 3. Convexity = Sum(t * (t + 1) * PV) / (Dirty Price * (1 + yield)^2)
        double convexity = (dirtyPrice > 0) ? convexitySum / (dirtyPrice * Math.pow(1.0 + currentYield, 2)) : 0.0;

        return new RiskMetricsResult(macaulayDuration, modifiedDuration, convexity);
    }
}