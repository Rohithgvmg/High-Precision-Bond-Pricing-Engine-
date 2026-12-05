package com.yubi.bondengine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yubi.bondengine.engine.*;
import com.yubi.bondengine.engine.PricingEngine.PricingResult;
import com.yubi.bondengine.engine.RiskMetricsEngine.RiskMetricsResult;
import com.yubi.bondengine.engine.ElasticityEngine.ElasticityResult;
import com.yubi.bondengine.model.BatchBondInput;
import com.yubi.bondengine.model.BondInput;

import java.io.File;
import java.util.List;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        long startTime = System.currentTimeMillis();
        try {
            String inputFilePath = (args.length > 0) ? args[0] : "sample-input.json";
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());

            // Support both single bond object or batch array in JSON input
            List<BondInput> bonds;
            File inputFile = new File(inputFilePath);
            if (inputFile.length() == 0) {
                throw new IllegalArgumentException("Input file is empty.");
            }
            
            try {
                BatchBondInput batch = mapper.readValue(inputFile, BatchBondInput.class);
                bonds = batch.getBonds();
            } catch (Exception e) {
                // Fallback: assume single bond payload if batch wrapper is missing
                BondInput single = mapper.readValue(inputFile, BondInput.class);
                bonds = List.of(single);
            }

            // Determine optimal thread pool size based on available CPU cores
            int coreCount = Runtime.getRuntime().availableProcessors();
            ExecutorService executor = Executors.newFixedThreadPool(coreCount);
            
            System.out.printf("=== YUBI HIGH-THROUGHPUT BOND ENGINE (Threads: %d) ===\n", coreCount);

            List<CompletableFuture<Void>> futures = bonds.stream().map(input -> 
                CompletableFuture.runAsync(() -> processBond(input), executor)
            ).toList();

            // Block until all parallel calculations complete safely
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            executor.shutdown();

            long duration = System.currentTimeMillis() - startTime;
            System.out.printf("\nSuccessfully processed %d bond(s) in %d ms.\n", bonds.size(), duration);

        } catch (Exception e) {
            System.err.println("Error running bond pricing engine: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void processBond(BondInput input) {
        try {
            // 1. Generate Cash Flow Schedule
            List<ScheduleGenerator.CashFlow> schedule = ScheduleGenerator.generateSchedule(
                    input.getIssueDate(), input.getMaturityDate(),
                    input.getFaceValue(), input.getCouponRate(), input.getFrequency()
            );

            // 2. Initialize Yield Curve Engine
            YieldCurveEngine yieldCurve = new YieldCurveEngine(input.getYieldCurve());

            // 3. Compute Pricing
            PricingResult pricing = PricingEngine.calculatePrice(
                    input.getIssueDate(), input.getSettlementDate(), schedule,
                    yieldCurve, input.getDayCountConvention(), input.getFrequency(),
                    input.getFaceValue(), input.getCouponRate()
            );

            double benchmarkYield = yieldCurve.getZeroRate(
                    DayCountEngine.yearFraction(input.getSettlementDate(), input.getMaturityDate(), input.getDayCountConvention())
            );

            // 4. Compute Risk Metrics
            RiskMetricsResult risk = RiskMetricsEngine.calculateRiskMetrics(
                    input.getSettlementDate(), schedule, yieldCurve,
                    input.getDayCountConvention(), pricing.getDirtyPrice(), benchmarkYield
            );

            // 5. Compute Elasticity
            ElasticityResult elasticity = ElasticityEngine.calculateElasticity(
                    input.getFaceValue(), pricing.getCleanPrice(),
                    input.getMarketDemandBase(), input.getElasticityFactor()
            );

            // Thread-safe synchronized console logging for concurrent batch outputs
            synchronized (Main.class) {
                System.out.println("--------------------------------------------------");
                System.out.printf("Bond [Maturity: %s] | Clean: INR %.2f | Dirty: INR %.2f\n", 
                        input.getMaturityDate(), pricing.getCleanPrice(), pricing.getDirtyPrice());
                System.out.printf("Duration: %.2fYrs | Convexity: %.4f | Demand: %.2f units\n", 
                        risk.getMacaulayDuration(), risk.getConvexity(), elasticity.getProjectedDemand());
            }

        } catch (Exception e) {
            System.err.println("Failed to process bond: " + e.getMessage());
        }
    }
}
