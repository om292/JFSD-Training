
package com.ridehailing.service;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.vehicle.Vehicle;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class FareService {

    public static final int GST_PERCENT = 5;
    public static final int NIGHT_CHARGE_PERCENT = 20;
    public static final double MAX_SURGE = 2.0;

    // Calculate surge multiplier
    public double calculateSurge(
            boolean peakHour,
            boolean hotspot,
            int openRequests,
            int freeCaptains) {

        if (openRequests < 0 || freeCaptains < 0) {
            throw new IllegalArgumentException(
                    "Demand and supply cannot be negative"
            );
        }

        double surge = 1.0;

        if (peakHour) {
            surge += 0.1;

            if (hotspot) {
                surge += 0.3;
            }
        }

        int demand = openRequests + 1;

        if (freeCaptains == 0) {
            surge += 0.5;
        } else if (demand > freeCaptains) {
            surge += 0.25 *
                    (double) (demand - freeCaptains) / freeCaptains;
        }

        surge = BigDecimal.valueOf(surge)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();

        return Math.min(surge, MAX_SURGE);
    }

    // Generate final fare receipt
    public FareReceipt generateReceipt(
            Vehicle vehicle,
            double actualDistanceKm,
            long actualMinutes,
            long waitingMinutes,
            double surgeMultiplier,
            boolean nightRide,
            String couponCode,
            Money previousFees) {

        Objects.requireNonNull(vehicle, "Vehicle cannot be null");
        Objects.requireNonNull(previousFees, "Previous fees cannot be null");

        if (!Double.isFinite(actualDistanceKm)
                || actualDistanceKm < 0
                || actualMinutes < 0
                || waitingMinutes < 0
                || !Double.isFinite(surgeMultiplier)
                || surgeMultiplier < 1.0
                || surgeMultiplier > MAX_SURGE) {

            throw new IllegalArgumentException("Invalid fare details");
        }

        // 1. Fare before surge
        Money fareBeforeSurge =
                vehicle.calculateBaseFare(actualDistanceKm, actualMinutes);

        // 2. Waiting charge: first 3 minutes free
        long chargeableWaitingMinutes =
                Math.max(0, waitingMinutes - 3);

        Money waitingCharge =
                Money.of(chargeableWaitingMinutes);

        // 3. Surge charge
        Money surgeCharge =
                fareBeforeSurge.times(surgeMultiplier - 1.0);

        // 4. Night charge: 20% of fare + surge
        Money nightCharge = Money.ZERO;

        if (nightRide) {
            nightCharge = fareBeforeSurge
                    .plus(surgeCharge)
                    .times(NIGHT_CHARGE_PERCENT / 100.0);
        }

        // 5. Build immutable receipt
        return new FareReceipt(
                fareBeforeSurge,
                waitingCharge,
                surgeCharge,
                nightCharge,
                vehicle.minimumFare(),
                couponCode,
                previousFees
        );
    }

    // Convenience method without coupon or previous fees
    public FareReceipt generateReceipt(
            Vehicle vehicle,
            double actualDistanceKm,
            long actualMinutes,
            long waitingMinutes,
            double surgeMultiplier,
            boolean nightRide) {

        return generateReceipt(
                vehicle,
                actualDistanceKm,
                actualMinutes,
                waitingMinutes,
                surgeMultiplier,
                nightRide,
                null,
                Money.ZERO
        );
    }
}
