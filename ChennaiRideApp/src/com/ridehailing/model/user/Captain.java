
package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.exception.CaptainBusyException;
import com.ridehailing.exception.CaptainNotEligibleException;

import java.time.LocalDateTime;
import java.util.List;

public class Captain extends User {

    private static int nextId = 2001;

    private final Vehicle vehicle;
    private CaptainStatus status;
    private final double maxPreferredTripKm;
    private Money duesOwed;

    private String currentRideId;
    private LocalDateTime lastDropTime;
    private LocalDateTime acceptedAt;

    private int offersReceived;
    private int offersAccepted;

    // Constructor 1: Default captain
    public Captain(String name, String phone,
                   Location location, Vehicle vehicle) {

        this(name, phone, location, vehicle, 60.0);
    }

    // Constructor 2: Captain with preferred trip distance
    public Captain(String name, String phone,
                   Location location, Vehicle vehicle,
                   double maxPreferredTripKm) {

        this("CAP-" + nextId++, name, phone, location,
             vehicle, maxPreferredTripKm, List.of(), Money.ZERO);
    }

    // Constructor 3: Existing captain with past ratings and dues
    public Captain(String id, String name, String phone,
                   Location location, Vehicle vehicle,
                   double maxPreferredTripKm,
                   List<Integer> pastRatings,
                   Money openingDues) {

        super(id, name, phone, location);

        if (vehicle == null) {
            throw new IllegalArgumentException("Vehicle is required");
        }

        if (maxPreferredTripKm <= 0) {
            throw new IllegalArgumentException("Preferred trip distance must be positive");
        }

        if (pastRatings == null || openingDues == null ||
            openingDues.isLessThan(Money.ZERO)) {
            throw new IllegalArgumentException("Invalid captain details");
        }

        this.vehicle = vehicle;
        this.maxPreferredTripKm = maxPreferredTripKm;
        this.status = CaptainStatus.KYC_PENDING;
        this.duesOwed = openingDues;

        this.currentRideId = null;
        this.lastDropTime = null;
        this.acceptedAt = null;

        this.offersReceived = 0;
        this.offersAccepted = 0;

        for (int rating : pastRatings) {
            receiveRating(rating);
        }
    }

    @Override
    public String getRole() {
        return "Captain";
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public CaptainStatus getStatus() {
        return status;
    }

    public double getMaxPreferredTripKm() {
        return maxPreferredTripKm;
    }

    public Money getDuesOwed() {
        return duesOwed;
    }

    public String getCurrentRideId() {
        return currentRideId;
    }

    public LocalDateTime getLastDropTime() {
        return lastDropTime;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public int getOffersReceived() {
        return offersReceived;
    }

    public int getOffersAccepted() {
        return offersAccepted;
    }

    // KYC verification
    public void verifyKyc() {
        if (status != CaptainStatus.KYC_PENDING) {
            throw new IllegalStateException("KYC is not pending");
        }

        status = CaptainStatus.OFFLINE;
    }

    // Captain goes online
    public void goOnline(Location location, LocalDateTime time)
            throws CaptainNotEligibleException {

        if (status != CaptainStatus.OFFLINE) {
            throw new CaptainNotEligibleException(
                "Captain must be OFFLINE before going online"
            );
        }

        if (location == null || time == null) {
            throw new IllegalArgumentException("Location and time are required");
        }

        if (lastDropTime != null && time.isBefore(lastDropTime)) {
            throw new CaptainNotEligibleException(
                "Captain is not free until the previous ride ends"
            );
        }

        moveTo(location);
        status = CaptainStatus.AVAILABLE;
    }

    // Captain goes offline
    public void goOffline() throws CaptainBusyException {

        if (status == CaptainStatus.ON_RIDE) {
            throw new CaptainBusyException(
                "Captain cannot go offline during a ride"
            );
        }

        if (status == CaptainStatus.KYC_PENDING) {
            throw new IllegalStateException("Captain has not completed KYC");
        }

        status = CaptainStatus.OFFLINE;
    }

    // Release captain if a ride is cancelled before completion
    public void releaseFromRide(Location currentLocation) {
        if (status == CaptainStatus.ON_RIDE) {
            if (currentLocation != null) {
                moveTo(currentLocation);
            }
            currentRideId = null;
            acceptedAt = null;
            status = CaptainStatus.AVAILABLE;
        }
    }

    // Accept a ride
    public void acceptRide(String rideId, LocalDateTime time)
            throws CaptainBusyException {

        if (status != CaptainStatus.AVAILABLE) {
            throw new CaptainBusyException(
                "Captain is not available to accept rides"
            );
        }

        if (rideId == null || rideId.isBlank() || time == null) {
            throw new IllegalArgumentException("Invalid ride details");
        }

        offersReceived++;
        offersAccepted++;

        currentRideId = rideId;
        acceptedAt = time;
        status = CaptainStatus.ON_RIDE;
    }

    // Record an offer that was received but not accepted
    public void recordRejectedOffer() {
        offersReceived++;
    }

    // Captain reaches pickup
    public void reachPickup(Location pickup)
            throws IllegalStateException {

        if (status != CaptainStatus.ON_RIDE) {
            throw new IllegalStateException("Captain is not on a ride");
        }

        if (pickup == null) {
            throw new IllegalArgumentException("Pickup location is required");
        }

        moveTo(pickup);
    }

    // Captain finishes a ride
    public void finishRide(Location drop, LocalDateTime time)
            throws IllegalStateException {

        if (status != CaptainStatus.ON_RIDE) {
            throw new IllegalStateException("Captain is not on a ride");
        }

        if (drop == null || time == null) {
            throw new IllegalArgumentException("Drop location and time are required");
        }

        if (acceptedAt != null && time.isBefore(acceptedAt)) {
            throw new IllegalArgumentException("Finish time cannot be before acceptance");
        }

        moveTo(drop);
        lastDropTime = time;

        currentRideId = null;
        acceptedAt = null;
        status = CaptainStatus.AVAILABLE;
    }

    public void addDues(Money amount) {
        if (amount == null || amount.isZero()) {
            throw new IllegalArgumentException("Invalid dues amount");
        }

        duesOwed = duesOwed.plus(amount);
    }

    public void settleDues() {
        duesOwed = Money.ZERO;
    }

    public void settleDues(Money amount) {
        if (amount == null || amount.isZero() ||
            amount.isGreaterThan(duesOwed)) {
            throw new IllegalArgumentException("Invalid settlement amount");
        }

        duesOwed = duesOwed.minus(amount);
    }

    public boolean isBlockedForCashRides() {
        return duesOwed.isGreaterThan(Money.of(500));
    }

    public boolean isFlagged() {
        return getRatingCount() >= 5 && getAverageRating() < 4.0;
    }

    public double getAcceptanceRate() {
        if (offersReceived == 0) {
            return 0.0;
        }

        return (offersAccepted * 100.0) / offersReceived;
    }
}
