# Yubi Engineering Campus Challenge — Problem 1: High-Precision Bond Pricing Engine

## Overview
A deterministic, high-throughput, lock-free Java 21 fixed-income valuation and risk-analytics engine built for large-scale batch processing.

## Tech Stack
* **Language & Runtime:** Java 21 (Eclipse Temurin)
* **Build Tool:** Apache Maven 3.9.6
* **Containerization:** Docker (Multi-stage Eclipse Temurin JRE Alpine)
* **Testing:** JUnit 5

## Architectural Execution Flow
1. **Ingestion (`BatchBondInput` / `BondInput`):** Deserializes JSON term sheets into deeply immutable DTOs (`final` fields, `@JsonCreator`, unmodifiable yield curve maps).
2. **Parallel Dispatch (`Main`):** Distributes the bond batch across an `ExecutorService` fixed thread pool sized to available logical CPU cores via `CompletableFuture`.
3. **Schedule & Day-Count (`ScheduleGenerator` / `DayCountEngine`):** Generates cash-flow timelines backward from maturity and computes year fractions (`ACT/365`, `ACT/360`, `30/360`).
4. **Valuation & Risk (`YieldCurveEngine` / `PricingEngine` / `RiskMetricsEngine` / `ElasticityEngine`):** Performs $O(\log N)$ yield curve interpolation, DCF discounting (Clean/Dirty prices, Accrued Interest), Macaulay/Modified duration, convexity, and price elasticity of demand.
5. **Telemetry:** Aggregates lock-free per-bond execution latencies and outputs throughput along with $p_{50}$, $p_{95}$, and $p_{99}$ metrics to `stdout`.

---

## One-Command Execution Routine
Run the following single command from the repository root to build the container image and execute the engine end-to-end on the sample evaluation dataset:

```bash
docker build -t yubi-bond-engine . && docker run --rm yubi-bond-engine 