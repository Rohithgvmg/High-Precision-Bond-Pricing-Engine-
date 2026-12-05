package com.yubi.bondengine.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yubi.bondengine.engine.DayCountEngine.Convention;
import com.yubi.bondengine.engine.ScheduleGenerator.Frequency;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

public class BondInput {
    private final double faceValue;
    private final double couponRate;
    private final Frequency frequency;
    private final LocalDate issueDate;
    private final LocalDate maturityDate;
    private final LocalDate settlementDate;
    private final Convention dayCountConvention;
    private final Map<Double, Double> yieldCurve;
    private final double marketDemandBase;
    private final double elasticityFactor;

    @JsonCreator
    public BondInput(
            @JsonProperty("faceValue") double faceValue,
            @JsonProperty("couponRate") double couponRate,
            @JsonProperty("frequency") Frequency frequency,
            @JsonProperty("issueDate") LocalDate issueDate,
            @JsonProperty("maturityDate") LocalDate maturityDate,
            @JsonProperty("settlementDate") LocalDate settlementDate,
            @JsonProperty("dayCountConvention") Convention dayCountConvention,
            @JsonProperty("yieldCurve") Map<Double, Double> yieldCurve,
            @JsonProperty("marketDemandBase") double marketDemandBase,
            @JsonProperty("elasticityFactor") double elasticityFactor) {
        
        this.faceValue = faceValue;
        this.couponRate = couponRate;
        this.frequency = frequency;
        this.issueDate = issueDate;
        this.maturityDate = maturityDate;
        this.settlementDate = settlementDate;
        this.dayCountConvention = dayCountConvention;
        // Wrap map to prevent external mutation (deep immutability)
        this.yieldCurve = yieldCurve != null ? Collections.unmodifiableMap(yieldCurve) : Collections.emptyMap();
        this.marketDemandBase = marketDemandBase;
        this.elasticityFactor = elasticityFactor;
    }

    // Getters only — NO setters allowed
    public double getFaceValue() { return faceValue; }
    public double getCouponRate() { return couponRate; }
    public Frequency getFrequency() { return frequency; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getMaturityDate() { return maturityDate; }
    public LocalDate getSettlementDate() { return settlementDate; }
    public Convention getDayCountConvention() { return dayCountConvention; }
    public Map<Double, Double> getYieldCurve() { return yieldCurve; }
    public double getMarketDemandBase() { return marketDemandBase; }
    public double getElasticityFactor() { return elasticityFactor; }
}
