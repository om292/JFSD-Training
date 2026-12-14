
package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;

public final class FareEstimate {

    private final Money baseFare;
    private final double surgeMultiplier;
    private final Money estimatedTotal;
    private final int estimatedMinutes;
    private final double distanceKm;

    public FareEstimate(Money baseFare, double surgeMultiplier,
                        Money estimatedTotal, int estimatedMinutes,
                        double distanceKm) {

        if (baseFare == null || estimatedTotal == null ||
            surgeMultiplier < 1.0 || surgeMultiplier > 2.0 ||
            estimatedMinutes < 1 || distanceKm <= 0) {
            throw new IllegalArgumentException("Invalid fare estimate");
        }

        this.baseFare = baseFare;
        this.surgeMultiplier = surgeMultiplier;
        this.estimatedTotal = estimatedTotal;
        this.estimatedMinutes = estimatedMinutes;
        this.distanceKm = distanceKm;
    }

    public Money getBaseFare() { return baseFare; }
    public double getSurgeMultiplier() { return surgeMultiplier; }
    public Money getEstimatedTotal() { return estimatedTotal; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public double getDistanceKm() { return distanceKm; }
}
