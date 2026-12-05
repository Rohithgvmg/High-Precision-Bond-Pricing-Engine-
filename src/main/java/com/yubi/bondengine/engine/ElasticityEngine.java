package com.yubi.bondengine.engine;

public class ElasticityEngine {

    public static class ElasticityResult {
        private final double priceChangePercent;
        private final double demandChangePercent;
        private final double projectedDemand;
        private final double priceElasticityOfDemand;

        public ElasticityResult(double priceChangePercent, double demandChangePercent,
                                double projectedDemand, double priceElasticityOfDemand) {
            this.priceChangePercent = priceChangePercent;
            this.demandChangePercent = demandChangePercent;
            this.projectedDemand = projectedDemand;
            this.priceElasticityOfDemand = priceElasticityOfDemand;
        }

        public double getPriceChangePercent() { return priceChangePercent; }
        public double getDemandChangePercent() { return demandChangePercent; }
        public double getProjectedDemand() { return projectedDemand; }
        public double getPriceElasticityOfDemand() { return priceElasticityOfDemand; }
    }

    /**
     * Calculates how buyer demand reacts to a bond's market price deviation from par (face value).
     * Standard inverse demand relationship: %Change in Demand = -ElasticityFactor * %Change in Price
     */
    public static ElasticityResult calculateElasticity(double faceValue, double cleanPrice,
                                                       double baseDemand, double elasticityFactor) {
        if (faceValue <= 0 || baseDemand < 0) {
            throw new IllegalArgumentException("Face value must be positive and base demand cannot be negative.");
        }

        // Percentage price deviation from par (Face Value)
        double priceChangeRatio = (cleanPrice - faceValue) / faceValue;
        double priceChangePercent = priceChangeRatio * 100.0;

        // Demand moves inversely to price (when bond gets cheaper, demand increases)
        double demandChangeRatio = -elasticityFactor * priceChangeRatio;
        double demandChangePercent = demandChangeRatio * 100.0;

        // Projected order book volume (clamped at 0 so demand never goes negative)
        double projectedDemand = Math.max(0.0, baseDemand * (1.0 + demandChangeRatio));

        // Direct Price Elasticity of Demand = (% Change in Quantity) / (% Change in Price)
        double elasticity = (priceChangeRatio != 0.0) ? (demandChangeRatio / priceChangeRatio) : -elasticityFactor;

        return new ElasticityResult(priceChangePercent, demandChangePercent, projectedDemand, elasticity);
    }
}