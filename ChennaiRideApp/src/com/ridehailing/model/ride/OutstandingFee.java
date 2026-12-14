package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable record of a cancellation or no-show fee owed by a customer
 * to the captain whose time was lost.
 */
public final class OutstandingFee {

    private final String rideId;
    private final Captain captain;
    private final Money amount;
    private final String reason;
    private final LocalDateTime assessedAt;

    public OutstandingFee(String rideId, Captain captain, Money amount,
                          String reason, LocalDateTime assessedAt) {
        if (rideId == null || rideId.isBlank() || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Ride ID and fee reason are required");
        }
        this.rideId = rideId;
        this.captain = Objects.requireNonNull(captain, "Captain cannot be null");
        this.amount = Objects.requireNonNull(amount, "Fee amount cannot be null");
        if (amount.isZero()) {
            throw new IllegalArgumentException("Outstanding fee must be positive");
        }
        this.reason = reason;
        this.assessedAt = Objects.requireNonNull(assessedAt, "Assessed time cannot be null");
    }

    public String getRideId() {
        return rideId;
    }

    public Captain getCaptain() {
        return captain;
    }

    public Money getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    @Override
    public String toString() {
        return amount + " to " + captain.getName() + " (" + reason + ", " + rideId + ")";
    }
}
