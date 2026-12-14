package com.ridehailing.service;

import com.ridehailing.exception.CaptainBusyException;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.exception.NoCaptainAvailableException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.CaptainStatus;

import java.time.LocalDateTime;
import java.util.*;

public class MatchingService {

    private static final double MAX_PICKUP_DISTANCE_KM = 7.5;
    private static final int MAX_REJECTIONS = 3;

    // Track excluded (rejected/cancelled) captains separately for each ride.
    private final Map<String, Set<String>> excludedCaptains = new HashMap<>();
    private final List<String> lastDispatchLog = new ArrayList<>();

    public void excludeCaptain(String rideId, String captainId) {
        if (rideId == null || captainId == null) {
            throw new IllegalArgumentException("Ride ID and captain ID are required");
        }
        excludedCaptains.computeIfAbsent(rideId, k -> new HashSet<>()).add(captainId);
    }

    public List<String> getLastDispatchLog() {
        return Collections.unmodifiableList(lastDispatchLog);
    }

    // Check captain eligibility and return human-readable reason if ineligible.
    public String ineligibilityReason(
            Captain captain,
            Ride ride,
            LocalDateTime now) {

        if (captain == null || ride == null || now == null) {
            return "invalid matching details";
        }

        if (captain.getStatus() == CaptainStatus.KYC_PENDING) {
            return "KYC pending";
        }
        if (captain.getStatus() == CaptainStatus.OFFLINE) {
            return "offline";
        }
        if (captain.getStatus() == CaptainStatus.ON_RIDE) {
            return "already on another ride";
        }

        if (captain.getLastDropTime() != null
                && captain.getLastDropTime().isAfter(now)) {
            return "not free yet (busy until " + captain.getLastDropTime().toLocalTime() + ")";
        }

        if (!captain.getVehicle().getType()
                .equals(ride.getRequest().getVehicleType())) {
            return "wrong vehicle type (" + captain.getVehicle().getType() + ")";
        }

        double distance = captain.getLocation()
                .distanceTo(ride.getRequest().getPickup());

        if (distance > MAX_PICKUP_DISTANCE_KM) {
            return String.format(
                    Locale.US,
                    "too far (%.1f km at %s)",
                    distance,
                    captain.getLocation().getName()
            );
        }

        if (ride.getRequest().getPaymentMethod() == PaymentMethod.CASH
                && captain.isBlockedForCashRides()) {
            return "blocked for cash rides (owes "
                    + captain.getDuesOwed() + ")";
        }

        Set<String> excluded = excludedCaptains.get(ride.getId());
        if (excluded != null && excluded.contains(captain.getId())) {
            return "already rejected or cancelled this ride";
        }

        return null;
    }

    // Find and assign the nearest eligible captain.
    public Captain dispatch(
            Ride ride,
            List<Captain> captains,
            LocalDateTime now)
            throws NoCaptainAvailableException,
                   CaptainBusyException,
                   InvalidRideStatusException {

        if (ride == null || captains == null || now == null) {
            throw new IllegalArgumentException("Ride, captains and time are required");
        }

        lastDispatchLog.clear();
        Set<String> excluded = excludedCaptains.computeIfAbsent(ride.getId(), k -> new HashSet<>());
        int rejectionCount = 0;

        while (rejectionCount < MAX_REJECTIONS) {
            List<Captain> eligible = new ArrayList<>();

            for (Captain captain : captains) {
                String reason = ineligibilityReason(captain, ride, now);
                if (reason == null) {
                    eligible.add(captain);
                } else if (captain.getVehicle().getType() == ride.getRequest().getVehicleType()) {
                    lastDispatchLog.add("Skipped " + captain.getId() + " (" + captain.getName() + "): " + reason);
                }
            }

            // Nearest captain first; ties broken by captain ID.
            eligible.sort(
                    Comparator
                            .comparingDouble((Captain c) -> c.getLocation()
                                    .distanceTo(ride.getRequest().getPickup()))
                            .thenComparing(Captain::getId)
            );

            if (eligible.isEmpty()) {
                break;
            }

            Captain captain = eligible.get(0);
            double tripDistance = ride.getRequest().getPickup()
                    .distanceTo(ride.getRequest().getDrop());

            // Captain rejects trips beyond preferred distance.
            if (tripDistance > captain.getMaxPreferredTripKm()) {
                captain.recordRejectedOffer();
                excluded.add(captain.getId());
                rejectionCount++;
                lastDispatchLog.add(String.format(
                        Locale.US,
                        "Offer rejected by %s (%s): trip %.1f km exceeds preferred max %.1f km",
                        captain.getId(), captain.getName(), tripDistance, captain.getMaxPreferredTripKm()));
                continue;
            }

            double pickupDistance = captain.getLocation()
                    .distanceTo(ride.getRequest().getPickup());

            boolean peak = ServiceArea.isPeakHour(now.toLocalTime());
            boolean congested = ServiceArea.isCongestedZone(captain.getLocation());
            long travelMinutes = captain.getVehicle().travelMinutes(pickupDistance, peak, congested);
            LocalDateTime eta = now.plusMinutes(travelMinutes);

            captain.acceptRide(ride.getId(), now);
            ride.assignCaptain(captain, now, eta);

            lastDispatchLog.add(String.format(
                    Locale.US,
                    "Offer accepted by %s (%s) at %s (%.2f km away, ETA %s)",
                    captain.getId(), captain.getName(), captain.getLocation().getName(),
                    pickupDistance, eta.toLocalTime()));

            return captain;
        }

        // No captain accepted the ride.
        ride.cancel(
                CancellationReason.NO_CAPTAIN_AVAILABLE,
                Party.SYSTEM,
                Money.ZERO,
                now
        );
        lastDispatchLog.add("Dispatch failed: no eligible captain accepted " + ride.getId());

        throw new NoCaptainAvailableException(
                "No eligible captain available for ride " + ride.getId()
        );
    }
}
