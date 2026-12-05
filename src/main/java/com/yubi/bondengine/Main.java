package com.yubi.bondengine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yubi.bondengine.engine.*;
import com.yubi.bondengine.engine.PricingEngine.PricingResult;
import com.yubi.bondengine.engine.RiskMetricsEngine.RiskMetricsResult;
import com.yubi.bondengine.engine.ElasticityEngine.ElasticityResult;
import com.yubi.bondengine.model.BondInput;

import java.io.File;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        try {
            String inputFilePath = (args.length > 0) ? args[0] : "sample-input.json";
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());

            BondInput input = mapper.readValue(new File(inputFilePath), BondInput.class);

            // 1. Generate Cash Flow Schedule
            List<ScheduleGenerator.CashFlow> schedule = ScheduleGenerator.generateSchedule(
                    input.getIssueDate(), input.getMaturityDate(),
                    input.getFaceValue(), input.getCouponRate(), input.getFrequency()
            );

            // 2. Initialize Yield Curve Engine
            YieldCurveEngine yieldCurve = new YieldCurveEngine(input.getYieldCurve());

            // 3. Compute Pricing (Dirty Price, Accrued Interest, Clean Price)
            PricingResult pricing = PricingEngine.calculatePrice(
                    input.getIssueDate(), input.getSettlementDate(), schedule,
                    yieldCurve, input.getDayCountConvention(), input.getFrequency(),
                    input.getFaceValue(), input.getCouponRate()
            );

            // Estimate current benchmark yield at maturity or weighted rate
            double benchmarkYield = yieldCurve.getZeroRate(
                    DayCountEngine.yearFraction(input.getSettlementDate(), input.getMaturityDate(), input.getDayCountConvention())
            );

            // 4. Compute Risk Metrics (Duration & Convexity)
            RiskMetricsResult risk = RiskMetricsEngine.calculateRiskMetrics(
                    input.getSettlementDate(), schedule, yieldCurve,
                    input.getDayCountConvention(), pricing.getDirtyPrice(), benchmarkYield
            );

            // 5. Compute Price Elasticity of Demand
            ElasticityResult elasticity = ElasticityEngine.calculateElasticity(
                    input.getFaceValue(), pricing.getCleanPrice(),
                    input.getMarketDemandBase(), input.getElasticityFactor()
            );

            // Output structured results
            System.out.println("=== YUBI BOND PRICING ENGINE RESULTS ===");
            System.out.printf("Clean Price:          INR %.2f\n", pricing.getCleanPrice());
            System.out.printf("Accrued Interest:     INR %.2f\n", pricing.getAccruedInterest());
            System.out.printf("Dirty Price:          INR %.2f\n", pricing.getDirtyPrice());
            System.out.printf("Macaulay Duration:    %.4f years\n", risk.getMacaulayDuration());
            System.out.printf("Modified Duration:    %.4f\n", risk.getModifiedDuration());
            System.out.printf("Convexity:            %.4f\n", risk.getConvexity());
            System.out.printf("Projected Demand:     %.2f units (Elasticity: %.2f)\n", 
                    elasticity.getProjectedDemand(), elasticity.getPriceElasticityOfDemand());

        } catch (Exception e) {
            System.err.println("Error running bond pricing engine: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}