package com.yubi.bondengine;

import com.yubi.bondengine.engine.*;
import com.yubi.bondengine.engine.DayCountEngine.Convention;
import com.yubi.bondengine.engine.ScheduleGenerator.CashFlow;
import com.yubi.bondengine.engine.ScheduleGenerator.Frequency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BondEngineTest {

    @Test
    void testCoreFinancialInvariant() {
        LocalDate issue = LocalDate.of(2024, 1, 1);
        LocalDate maturity = LocalDate.of(2029, 1, 1);
        LocalDate settlement = LocalDate.of(2026, 6, 1);

        List<CashFlow> schedule = ScheduleGenerator.generateSchedule(issue, maturity, 10000.0, 0.08, Frequency.SEMI_ANNUAL);
        YieldCurveEngine curve = new YieldCurveEngine(Map.of(0.5, 0.075, 1.0, 0.076, 3.0, 0.08, 5.0, 0.082));

        PricingEngine.PricingResult result = PricingEngine.calculatePrice(
                issue, settlement, schedule, curve, Convention.ACT_365, Frequency.SEMI_ANNUAL, 10000.0, 0.08
        );

        double calculatedDirty = result.getCleanPrice() + result.getAccruedInterest();
        assertEquals(result.getDirtyPrice(), calculatedDirty, 0.001, "Invariant Failed: Dirty != Clean + Accrued");
    }

    @Test
    void testInversePriceYieldRelationship() {
        LocalDate issue = LocalDate.of(2024, 1, 1);
        LocalDate maturity = LocalDate.of(2029, 1, 1);
        LocalDate settlement = LocalDate.of(2026, 6, 1);
        List<CashFlow> schedule = ScheduleGenerator.generateSchedule(issue, maturity, 10000.0, 0.08, Frequency.SEMI_ANNUAL);

        YieldCurveEngine lowYieldCurve = new YieldCurveEngine(Map.of(5.0, 0.05));
        YieldCurveEngine highYieldCurve = new YieldCurveEngine(Map.of(5.0, 0.12));

        PricingEngine.PricingResult lowYieldPrice = PricingEngine.calculatePrice(
                issue, settlement, schedule, lowYieldCurve, Convention.ACT_365, Frequency.SEMI_ANNUAL, 10000.0, 0.08
        );

        PricingEngine.PricingResult highYieldPrice = PricingEngine.calculatePrice(
                issue, settlement, schedule, highYieldCurve, Convention.ACT_365, Frequency.SEMI_ANNUAL, 10000.0, 0.08
        );

        assertTrue(lowYieldPrice.getDirtyPrice() > highYieldPrice.getDirtyPrice(), 
                "Economic Invariant Failed: Lower yields must produce higher bond prices.");
    }

    @Test
    void testAllDayCountConventions() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate end = LocalDate.of(2025, 1, 1);

        double act365 = DayCountEngine.yearFraction(start, end, Convention.ACT_365);
        double act360 = DayCountEngine.yearFraction(start, end, Convention.ACT_360);
        double thirty360 = DayCountEngine.yearFraction(start, end, Convention.THIRTY_360);

        assertTrue(act365 > 0 && act360 > 0 && thirty360 > 0, "Day count fractions must be positive.");
    }

    @Test
    void testYieldCurveInterpolationAndClamping() {
        YieldCurveEngine curve = new YieldCurveEngine(Map.of(1.0, 0.05, 5.0, 0.08));
        
        // Test interpolation
        double midRate = curve.getZeroRate(3.0);
        assertEquals(0.065, midRate, 0.001, "Interpolation failed at midpoint.");

        // Test boundary clamping (out of lower/upper bounds)
        double lowClamp = curve.getZeroRate(0.5);
        assertEquals(0.05, lowClamp, 0.001, "Lower curve clamping failed.");

        double highClamp = curve.getZeroRate(10.0);
        assertEquals(0.08, highClamp, 0.001, "Upper curve clamping failed.");
    }

    @Test
    void testElasticityBounds() {
        // Test normal elasticity calculation
        ElasticityEngine.ElasticityResult res = ElasticityEngine.calculateElasticity(1000.0, 950.0, 500.0, 1.5);
        assertTrue(res.getProjectedDemand() > 500.0, "Demand should increase when price is below par.");

        // Test invalid face value rejection
        assertThrows(IllegalArgumentException.class, () -> {
            ElasticityEngine.calculateElasticity(0.0, 950.0, 500.0, 1.5);
        }, "Should throw exception on zero face value.");
    }
}