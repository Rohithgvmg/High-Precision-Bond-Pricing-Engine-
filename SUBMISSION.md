# Problem 1: High-Precision Bond Pricing Engine
**Candidate Name:** Gudimetla Rohith Gana Veera Manikanta  
**Institution & Roll Identifier:** VIT-AP University | CSE (Expected June 2027)  
**GitHub Repository Link:** https://github.com/Rohithgvmg/High-Precision-Bond-Pricing-Engine-
**Target Commit Hash:** [Insert Git Commit SHA]  

---

### 1. Problem Definition
The objective is to engineer a deterministic, high-throughput bond pricing engine that ingests multi-instrument financial term sheets and market data, calculates exact cash-flow schedules, applies financial day-count conventions, prices assets via discounted cash flows, evaluates risk sensitivities (duration and convexity), and models price elasticity of demand under stress.

### 2. Solution Approach & Usecase
* **Ingestion:** Reads batch or single-bond JSON payloads containing face values, coupon rates, frequencies, settlement dates, and yield curves.
* **Schedule & Day-Count Generation:** Traces payment timelines backward from maturity, mapping exact cash flows while standardizing year fractions via `ACT_365`, `ACT_360`, or `30/360` conventions.
* **Discounting & Risk:** Interpolates market zero-rates from the yield curve, calculates present values, aggregates Clean/Dirty prices, computes accrued interest, and evaluates duration/convexity alongside buyer order elasticity.

### 3. User Interface Design
Designed as a high-performance **Command-Line Interface (CLI)** optimized for headless container execution, streaming structured analytical summaries directly to `stdout` or container logs for easy parsing by automated benchmarking pipelines.

### 4. System Architecture & Technical Approach
* **Language & Runtime:** Pure Java 21 leveraging the JVM's strict typing, primitive memory management, and high-performance threading primitives.
* **Concurrency Model:** Multi-threaded parallel stream processing orchestrated via a fixed thread pool sized dynamically to host CPU cores (16-core allocation), executing asynchronous `CompletableFuture` batch tasks.
* **Immutability Architecture:** Strict thread safety achieved through immutable data transfer objects (`final` fields, constructor injection via Jackson `@JsonCreator`, and unmodifiable collections) enabling lock-free concurrent evaluations.

### 5. Invariants, Concurrency & Edge Conditions
* **Automated Test Suite (5/5 Passing):** Verified via JUnit 5 covering core financial invariants (`Dirty Price = Clean Price + Accrued Interest`), inverse price-yield economic relationships, multi-convention day-count accuracy, yield curve interpolation/boundary clamping, and input validation bounds.
* **Thread-Safety Invariant:** Zero synchronization locks required during batch processing due to immutable state isolation.

### 6. Empirical Benchmarks & Performance Metrics
* **Workload Scale:** Stress-tested against a massive batch of **5,000 complex bond instruments** concurrently.
* **Throughput:** **5,470.46 to 8,547.01 bonds/sec** aggregated across 16 CPU cores.
* **Latency Percentiles:** 
  * Total Execution Time (5,000 bonds): **585 ms – 914 ms**
  * **p50 (Median):** 0.00 ms
  * **p95:** 1.00 ms
  * **p99:** 3.00 ms

### 7. Trade-Off Analysis & Scalability Limits
* **Trade-Off:** Chose in-memory JVM execution over a persistent database layer to eliminate I/O bottlenecks and maximize raw calculation throughput.
* **Bottleneck at 10x Scale:** Network I/O and JSON parsing overhead during massive batch ingestions. **Remediation:** Introduce asynchronous streaming JSON parsers (Jackson streaming API) and pre-allocated object memory pools.

### 8. AI Assistance Audit Log (Mandatory)
* **Tools Utilized:** AI engineering assistants were used to prototype modular package layouts and verify financial mathematics formulas.
* **Flawed Logic & Fix:** AI initially proposed mutable configuration objects with standard getters/setters. *Diagnosis:* This introduced severe multi-threaded race conditions during parallel batch execution. *Fix:* Refactored configuration objects into immutable records/classes using `@JsonCreator` and `final` field assignment.
