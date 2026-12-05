package com.yubi.bondengine.engine;

import java.util.Map;
import java.util.TreeMap;

public class YieldCurveEngine {

    private final TreeMap<Double, Double> curveMap;

    // curveMap takes maturity in years as key (e.g., 0.5, 1.0, 5.0) and interest rate as value (e.g., 0.075)
    public YieldCurveEngine(Map<Double, Double> rawCurve) {
        this.curveMap = new TreeMap<>(rawCurve);
    }

    public double getZeroRate(double timeInYears) {
        if (curveMap.containsKey(timeInYears)) {
            return curveMap.get(timeInYears);
        }

        Double lowerKey = curveMap.lowerKey(timeInYears);
        Double upperKey = curveMap.higherKey(timeInYears);

        // Edge cases: if time is outside known curve bounds, clamp to nearest known rate
        if (lowerKey == null) return curveMap.get(upperKey);
        if (upperKey == null) return curveMap.get(lowerKey);

        // Linear interpolation formula: y = y1 + (x - x1) * (y2 - y1) / (x2 - x1)
        double x1 = lowerKey;
        double x2 = upperKey;
        double y1 = curveMap.get(lowerKey);
        double y2 = curveMap.get(upperKey);

        return y1 + (timeInYears - x1) * (y2 - y1) / (x2 - x1);
    }

    public double getDiscountFactor(double timeInYears) {
        double rate = getZeroRate(timeInYears);
        // Continuous or annual discounting standard: DF = 1 / (1 + r)^t
        return 1.0 / Math.pow(1.0 + rate, timeInYears);
    }
}