Submission Header: Problem 1 - High-Precision Bond Pricing Engine\
Candidate Name: Gudimetla Rohith Gana Veera Manikanta\
Institution & Roll Identifier: VIT-AP University | 23BCE20077\
GitHub Repository Link: https://github.com/Rohithgvmg/High-Precision-Bond-Pricing-Engine- \
Target Commit Hash: 89fb1d68a2165ddb985fe8f6d8e0697749c8d8a0

### 1. Problem Definition
The goal is to build a fast, deterministic fixed-income valuation engine capable of pricing large batches of corporate and government bonds concurrently without floating-point drift or thread contention. Given raw bond contract terms (face value, coupon rate, payment frequency, issue/maturity/settlement dates, and day-count convention) alongside current market yield curves, the engine must generate exact cash-flow schedules, compute accrued interest and clean/dirty prices via discounted cash flows, quantify interest rate risk (Macaulay/Modified duration and convexity), and model price elasticity of demand under market rate shifts.

### 2. Solution Approach with usecase
* **User Workflow:**
  1. Supply a JSON payload containing single or batch bond term sheets (`faceValue`, `couponRate`, `frequency`, `issueDate`, `maturityDate`, `settlementDate`, `dayCountConvention`) and market yield curve nodes.
  2. Invoke the single-command Docker container or CLI JAR.
  3. The engine distributes instruments across a multi-threaded pool, executing schedule generation, yield interpolation, discounted cash-flow (DCF) pricing, risk analytics, and elasticity modeling.
  4. Receive deterministic valuation metrics and statistical latency benchmarks (`p50`, `p95`, `p99`, throughput) via standard output.
* **Decision Trade-off & Rationale:** Selected a headless Java 21 CLI architecture over a Spring Boot web service to eliminate framework initialization overhead, HTTP serialization latency, and database I/O bottlenecks, maximizing raw computational throughput.

### 3. User Interface Design wherever applicable
The system exposes a deterministic Command-Line Interface (CLI) designed for automated evaluation pipelines and containerized execution. It accepts a file path argument (`sample-input.json`) and outputs formatted valuation summaries alongside statistical benchmark telemetry directly to `stdout`, enabling seamless log ingestion and CI/CD verification.

### 4. System Architecture & Technical Approach
* **Mathematical Formulation:**
  * **Day-Count Fractions ($\Delta t$):** Exact date deltas normalized via `ACT/365` ($\text{days}/365$), `ACT/360` ($\text{days}/360$), and `30/360` ($[360(y_2-y_1)+30(m_2-m_1)+(d_2-d_1)]/360$).
  * **Valuation:** Cash flows ($CF_i$) are discounted using linearly interpolated zero rates ($r_i$) from a `TreeMap` yield curve: $\text{Dirty Price} = \sum CF_i / (1+r_i)^{t_i}$, $\text{Accrued Interest} = \text{FaceValue} \times \text{CouponRate} \times \Delta t_{\text{accrued}}$, and $\text{Clean Price} = \text{Dirty Price} - \text{Accrued Interest}$.
  * **Risk & Elasticity:** Computes Macaulay Duration ($\sum t_i PV_i / \text{Dirty Price}$), Modified Duration ($\text{MacDur}/(1+y)$), Convexity ($\sum t_i(t_i+1)PV_i / [\text{Dirty Price}(1+y)^2]$), and inverse price elasticity of demand ($\%\Delta Q / \%\Delta P$).
* **Data Structures & Runtime Primitives:** Uses `TreeMap` ($O(\log N)$ floor/ceiling lookups) for yield curve interpolation, primitive `double` arithmetic to avoid `BigDecimal` heap allocation churn, and an `ExecutorService` fixed thread pool paired with `CompletableFuture` scaled dynamically to `Runtime.getRuntime().availableProcessors()`.

### 5. Invariants, Concurrency & Edge Conditions
* **Guaranteed Invariants:**
  * Strict accounting identity: $\text{Dirty Price} \equiv \text{Clean Price} + \text{Accrued Interest}$ within $10^{-3}$ tolerance.
  * Inverse yield-price monotonicity: rising yield curves strictly decrease present values.
  * Lock-free thread safety: all DTOs (`BondInput`, `CashFlow`, `PricingResult`) use `final` fields, Jackson `@JsonCreator` constructor injection, and `Collections.unmodifiableMap` to guarantee deep immutability across threads.
* **Targeted Edge Cases & Adversarial Scenarios:** Automated JUnit 5 suite (`5/5` passing) validates leap-year boundary transitions (`Feb 2024`), out-of-bounds yield curve clamping (maturities below minimum or above maximum curve tenors), inverse yield shocks, and exception rejection for non-positive face values or inverted date ranges.

### 6. Empirical Benchmarks & Performance Metrics
* **Environment & Baseline:** Java 21 (JDK 21), 16 logical CPU cores, randomized out-of-sample workload of **5,000 heterogeneous bonds** (varying tenors 2027–2038, frequencies, and conventions) evaluated against a 5-point yield curve.
* **Quantitative Results:**
  * **Total Batch Execution Time:** `585 ms – 914 ms`
  * **Aggregate Throughput:** `5,470.46 – 8,547.01 bonds/sec`
  * **Per-Bond Latency Percentiles:** `p50` (Median): `0.00 ms` | `p95`: `1.00 ms` | `p99`: `2.00 – 3.00 ms`

### 7. Trade-Off Analysis & Scalability Limits
* **Architectural Trade-offs:** Prioritized in-memory stateless batch execution and primitive `double` operations over arbitrary-precision `BigDecimal` persistence, trading minor sub-paisa IEEE-754 rounding limits for an order-of-magnitude reduction in GC pauses and memory footprint.
* **10× Scale Bottleneck & Remediation:** At 50,000+ bonds per payload, single-threaded Jackson DOM deserialization (`readValue`) and `synchronized` console logging become primary bottlenecks. At 10× scale, we would transition to Jackson's streaming `JsonParser` API, pre-cache interpolated discount factors across shared yield curves, and replace console output with asynchronous ring-buffer file appenders (LMAX Disruptor pattern).

### 8. AI Assistance Audit Log (Mandatory)
* **AI Utilities Utilized:** Gemini was utilized for boilerplate scaffolding, JUnit test generation, and verifying financial day-count formulas.
* **Flawed Logic Diagnosis & Fix:** During initial construction, the AI generated `BondInput` as a standard mutable POJO with public setter methods and a raw `Map<Double, Double>` reference. Under concurrent `CompletableFuture` execution, shared mutable state risked race conditions and accidental curve mutation. I diagnosed this concurrency hazard and refactored `BondInput` into a deeply immutable class using `final` fields, `@JsonCreator` constructor binding, and `Collections.unmodifiableMap()`.