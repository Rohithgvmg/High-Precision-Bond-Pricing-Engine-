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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) {
        long totalStartTime = System.currentTimeMillis();
        try {
            String inputFilePath = (args.length > 0) ? args[0] : "sample-input.json";
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());

            File inputFile = new File(inputFilePath);
            List<BondInput> bonds;
            try {
                BatchBondInput batch = mapper.readValue(inputFile, BatchBondInput.class);
                bonds = batch.getBonds();
            } catch (Exception e) {
                BondInput single = mapper.readValue(inputFile, BondInput.class);
                bonds = List.of(single);
            }

            int coreCount = Runtime.getRuntime().availableProcessors();
            ExecutorService executor = Executors.newFixedThreadPool(coreCount);
            
            System.out.printf("=== YUBI HIGH-THROUGHPUT BOND ENGINE (Cores: %d, Workload: %d bonds) ===\n", 
                    coreCount, bonds.size());

            List<Long> latencyList = Collections.synchronizedList(new ArrayList<>());

            List<CompletableFuture<Void>> futures = bonds.stream().map(input -> 
                CompletableFuture.runAsync(() -> {
                    long start = System.nanoTime();
                    processBond(input);
                    long durationNano = System.nanoTime() - start;
                    latencyList.add(durationNano / 1_000_000); // convert to ms / micros
                }, executor)
            ).toList();

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            executor.shutdown();

            long totalDuration = System.currentTimeMillis() - totalStartTime;

            // Compute Statistical Performance Metrics (Pillar 3)
            Collections.sort(latencyList);
            double p50 = getPercentile(latencyList, 50.0);
            double p95 = getPercentile(latencyList, 95.0);
            double p99 = getPercentile(latencyList, 99.0);
            double throughput = (bonds.size() / (double) totalDuration) * 1000.0;

            System.out.println("\n================ STATISTICAL PERFORMANCE BENCHMARKS ================");
            System.out.printf("Total Execution Time:  %d ms\n", totalDuration);
            System.out.printf("Throughput:            %.2f bonds/sec\n", throughput);
            System.out.printf("Latency - p50 (Median): %.2f ms\n", p50);
            System.out.printf("Latency - p95:         %.2f ms\n", p95);
            System.out.printf("Latency - p99:         %.2f ms\n", p99);
            System.out.println("======================================================================");

        } catch (Exception e) {
            System.err.println("Error running bond pricing engine: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void processBond(BondInput input) {
        List<ScheduleGenerator.CashFlow> schedule = ScheduleGenerator.generateSchedule(
                input.getIssueDate(), input.getMaturityDate(),
                input.getFaceValue(), input.getCouponRate(), input.getFrequency()
        );
        YieldCurveEngine yieldCurve = new YieldCurveEngine(input.getYieldCurve());
        PricingResult pricing = PricingEngine.calculatePrice(
                input.getIssueDate(), input.getSettlementDate(), schedule,
                yieldCurve, input.getDayCountConvention(), input.getFrequency(),
                input.getFaceValue(), input.getCouponRate()
        );
        double benchmarkYield = yieldCurve.getZeroRate(
                DayCountEngine.yearFraction(input.getSettlementDate(), input.getMaturityDate(), input.getDayCountConvention())
        );
        RiskMetricsEngine.calculateRiskMetrics(
                input.getSettlementDate(), schedule, yieldCurve,
                input.getDayCountConvention(), pricing.getDirtyPrice(), benchmarkYield
        );
        ElasticityEngine.calculateElasticity(
                input.getFaceValue(), pricing.getCleanPrice(),
                input.getMarketDemandBase(), input.getElasticityFactor()
        );
    }

    private static double getPercentile(List<Long> sortedList, double percentile) {
        if (sortedList.isEmpty()) return 0.0;
        int index = (int) Math.ceil(percentile / 100.0 * sortedList.size()) - 1;
        index = Math.max(0, Math.min(index, sortedList.size() - 1));
        return sortedList.get(index);
    }
}
