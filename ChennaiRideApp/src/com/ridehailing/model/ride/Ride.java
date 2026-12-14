package com.ridehailing.model.ride;

import com.ridehailing.exception.InvalidOtpException;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public class Ride {

    private static int nextId = 5001;
    private static final Random RANDOM = new Random(42);

    private final String id;
    private final String otp;
    private final RideRequest request;
    private final double surgeMultiplier;
    private final FareEstimate fareEstimate;

    private RideStatus status;
    private Captain captain;
    private LocalDateTime assignedAt;
    private LocalDateTime eta;
    private LocalDateTime arrivedAt;
    private LocalDateTime startedAt;
    private LocalDateTime expectedDropTime;
    private LocalDateTime tripEndedAt;
    private LocalDateTime completedAt;

    private int wrongOtpAttempts;
    private boolean destinationChanged;
    private boolean reachedDestination;
    private boolean endEarly;

    private Location plannedDrop;
    private Location currentLocation;
    private final List<Location> travelledLocations;
    private final List<TimelineEntry> timeline;

    private CancellationReason cancellationReason;
    private Money cancellationFee;
    private FareReceipt receipt;
    private PaymentStatus paymentStatus;

    public Ride(RideRequest request, double surgeMultiplier,
                FareEstimate fareEstimate) {

        if (request == null || fareEstimate == null ||
                surgeMultiplier < 1.0 || surgeMultiplier > 2.0) {
            throw new IllegalArgumentException("Invalid ride details");
        }

        this.id = "RIDE-" + nextId++;
        this.otp = String.format("%04d", RANDOM.nextInt(10000));
        this.request = request;
        this.surgeMultiplier = surgeMultiplier;
        this.fareEstimate = fareEstimate;

        this.status = RideStatus.REQUESTED;
        this.plannedDrop = request.getDrop();
        this.currentLocation = request.getPickup();

        this.travelledLocations = new ArrayList<>();
        this.travelledLocations.add(request.getPickup());

        this.timeline = new ArrayList<>();
        this.timeline.add(new TimelineEntry(
                request.getRequestedAt(), status, "Ride requested"
        ));

        this.wrongOtpAttempts = 0;
        this.destinationChanged = false;
        this.reachedDestination = false;
        this.endEarly = false;
        this.cancellationFee = Money.ZERO;
        this.receipt = null;
        this.paymentStatus = PaymentStatus.NOT_ATTEMPTED;
    }

    public String getId() {
        return id;
    }

    public RideRequest getRequest() {
        return request;
    }

    public RideStatus getStatus() {
        return status;
    }

    public Captain getCaptain() {
        return captain;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public LocalDateTime getEta() {
        return eta;
    }

    public LocalDateTime getArrivedAt() {
        return arrivedAt;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getExpectedDropTime() {
        return expectedDropTime;
    }

    public LocalDateTime getTripEndedAt() {
        return tripEndedAt;
    }

    public double getSurgeMultiplier() {
        return surgeMultiplier;
    }

    public FareEstimate getFareEstimate() {
        return fareEstimate;
    }

    public Location getPlannedDrop() {
        return plannedDrop;
    }

    public Location getCurrentLocation() {
        return currentLocation;
    }

    public CancellationReason getCancellationReason() {
        return cancellationReason;
    }

    public Money getCancellationFee() {
        return cancellationFee;
    }

    public int getWrongOtpAttempts() {
        return wrongOtpAttempts;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public FareReceipt getReceipt() {
        return receipt;
    }

    public List<TimelineEntry> getTimeline() {
        return Collections.unmodifiableList(timeline);
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public boolean isDestinationChanged() {
        return destinationChanged;
    }

    public boolean isEndEarly() {
        return endEarly;
    }

    public boolean hasReachedDestination() {
        return reachedDestination;
    }

    public long getWaitingMinutes() {
        if (arrivedAt == null || startedAt == null) {
            return 0;
        }
        return Math.max(0, Duration.between(arrivedAt, startedAt).toMinutes());
    }

    public long getActualTripMinutes() {
        if (startedAt == null || tripEndedAt == null) {
            return Math.max(1, fareEstimate.getEstimatedMinutes());
        }
        return Math.max(1, Duration.between(startedAt, tripEndedAt).toMinutes());
    }

    public void attachReceipt(FareReceipt receipt) {
        if (receipt == null) {
            throw new IllegalArgumentException("Receipt cannot be null");
        }
        if (this.receipt != null) {
            throw new IllegalStateException("Receipt already generated");
        }
        if (status != RideStatus.IN_PROGRESS &&
                status != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException(
                    "Receipt can only be attached after the trip"
            );
        }
        this.receipt = receipt;
    }

    private void requireStatus(RideStatus expected)
            throws InvalidRideStatusException {
        if (status != expected) {
            throw new InvalidRideStatusException(
                    "Expected " + expected + " but ride is " + status
            );
        }
    }

    private void record(LocalDateTime time, String note) {
        timeline.add(new TimelineEntry(time, status, note));
    }

    public void assignCaptain(Captain captain, LocalDateTime at,
                              LocalDateTime eta)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.REQUESTED);

        if (captain == null || at == null || eta == null ||
                !captain.getVehicle().getType().equals(request.getVehicleType()) ||
                eta.isBefore(at)) {
            throw new IllegalArgumentException("Invalid captain assignment");
        }

        this.captain = captain;
        this.assignedAt = at;
        this.eta = eta;
        this.status = RideStatus.CAPTAIN_ASSIGNED;

        record(at, "Captain " + captain.getId() + " (" + captain.getName() + ") assigned, ETA " + eta.toLocalTime());
    }

    public void returnToMatching(LocalDateTime at, String note)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.CAPTAIN_ASSIGNED);
        if (at == null) {
            throw new IllegalArgumentException("Time cannot be null");
        }
        this.captain = null;
        this.assignedAt = null;
        this.eta = null;
        this.status = RideStatus.REQUESTED;
        record(at, note != null ? note : "Returned to matching");
    }

    public void markArrived(LocalDateTime at)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.CAPTAIN_ASSIGNED);

        if (at == null || at.isBefore(eta)) {
            throw new IllegalArgumentException("Captain arrived before ETA");
        }

        if (captain.getLocation().distanceTo(request.getPickup()) > 0.1) {
            throw new IllegalArgumentException(
                    "Captain must be within 100 metres of pickup"
            );
        }

        this.arrivedAt = at;
        this.status = RideStatus.CAPTAIN_ARRIVED;
        this.currentLocation = request.getPickup();

        record(at, "Captain reached pickup");
    }

    public String revealOtpTo(Customer customer) {
        if (customer == null || !request.getCustomer().equals(customer)) {
            throw new IllegalArgumentException(
                    "Only the ride customer can view OTP"
            );
        }
        return otp;
    }

    public void start(String enteredOtp, LocalDateTime at, int minutes)
            throws InvalidRideStatusException, InvalidOtpException {

        requireStatus(RideStatus.CAPTAIN_ARRIVED);

        if (at == null || minutes < 0) {
            throw new IllegalArgumentException("Invalid start details");
        }
        if (arrivedAt != null && at.isBefore(arrivedAt)) {
            throw new IllegalArgumentException("Trip cannot start before captain arrival");
        }

        if (!otp.equals(enteredOtp)) {
            wrongOtpAttempts++;
            int attemptsLeft = Math.max(0, 3 - wrongOtpAttempts);

            if (wrongOtpAttempts >= 3) {
                cancel(
                        CancellationReason.OTP_FAILED,
                        Party.SYSTEM,
                        Money.ZERO,
                        at
                );
                throw new InvalidOtpException(0,
                        "Wrong OTP entered 3 times. Ride auto-cancelled (" + id + ")");
            }

            record(at, "Wrong OTP attempt (" + wrongOtpAttempts + "/3)");
            throw new InvalidOtpException(attemptsLeft,
                    "Invalid OTP. Attempts left: " + attemptsLeft);
        }

        this.startedAt = at;
        this.expectedDropTime = at.plusMinutes(
                Math.max(minutes, fareEstimate.getEstimatedMinutes())
        );
        this.status = RideStatus.IN_PROGRESS;

        record(at, "OTP verified; trip started");
    }

    public void changeDestination(Location newDrop,
                                  LocalDateTime at, int remainingMinutes)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.IN_PROGRESS);

        if (destinationChanged || newDrop == null ||
                at == null || remainingMinutes < 1) {
            throw new IllegalArgumentException(
                    "Destination cannot be changed"
            );
        }
        if (at.isBefore(startedAt) || (expectedDropTime != null && at.isAfter(expectedDropTime))) {
            throw new IllegalArgumentException("Invalid destination change time");
        }

        double fraction = elapsedFraction(at);
        Location switchPoint = currentLocation.pointTowards(
                plannedDrop, fraction, "Mid-trip Switch Point");

        this.destinationChanged = true;
        this.currentLocation = switchPoint;
        this.travelledLocations.add(switchPoint);
        this.plannedDrop = newDrop;
        this.expectedDropTime = at.plusMinutes(remainingMinutes);

        record(at, "Destination changed at " + String.format(java.util.Locale.US, "%.2f",
                travelledLocations.get(0).distanceTo(switchPoint)) + " km to " + newDrop.getName());
    }

    public void endEarly(LocalDateTime at)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.IN_PROGRESS);

        if (at == null || expectedDropTime == null ||
                at.isBefore(startedAt) || at.isAfter(expectedDropTime)) {
            throw new IllegalArgumentException("Invalid early end time");
        }

        double fraction = elapsedFraction(at);
        Location earlyStop = currentLocation.pointTowards(
                plannedDrop, Math.max(0.05, fraction), "Early Drop");

        this.endEarly = true;
        this.reachedDestination = true;
        this.tripEndedAt = at;
        this.currentLocation = earlyStop;
        this.travelledLocations.add(earlyStop);

        record(at, "Customer ended trip early at " + String.format(java.util.Locale.US, "%.2f km", actualDistanceKm()));
    }

    public void reachDestination(LocalDateTime at)
            throws InvalidRideStatusException {

        requireStatus(RideStatus.IN_PROGRESS);

        if (at == null || expectedDropTime == null ||
                at.isBefore(expectedDropTime)) {
            throw new IllegalArgumentException(
                    "Cannot reach destination before expected time"
            );
        }

        this.reachedDestination = true;
        this.tripEndedAt = at;
        this.currentLocation = plannedDrop;
        this.travelledLocations.add(plannedDrop);

        record(at, "Destination reached (" + plannedDrop.getName() + ")");
    }

    private double elapsedFraction(LocalDateTime at) {
        if (startedAt == null || expectedDropTime == null) {
            return 0.5;
        }
        long total = Duration.between(startedAt, expectedDropTime).toMinutes();
        if (total <= 0) {
            return 0.5;
        }
        long elapsed = Duration.between(startedAt, at).toMinutes();
        return Math.min(0.95, Math.max(0.1, (double) elapsed / total));
    }

    public void markPaymentPending(LocalDateTime at)
            throws InvalidRideStatusException {

        if (status != RideStatus.IN_PROGRESS &&
                status != RideStatus.PAYMENT_PENDING) {
            throw new InvalidRideStatusException(
                    "Ride cannot enter payment pending"
            );
        }

        if (at == null) {
            throw new IllegalArgumentException("Time cannot be null");
        }

        status = RideStatus.PAYMENT_PENDING;
        paymentStatus = PaymentStatus.FAILED;

        record(at, "Payment pending");
    }

    public void complete(Payable method, LocalDateTime at)
            throws InvalidRideStatusException {

        if (status != RideStatus.IN_PROGRESS &&
                status != RideStatus.PAYMENT_PENDING) {
            throw new InvalidRideStatusException(
                    "Ride cannot be completed"
            );
        }

        if (method == null || at == null || !reachedDestination ||
                receipt == null ||
                method.status() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Successful payment, receipt and completed trip are required"
            );
        }

        paymentStatus = PaymentStatus.SUCCESS;
        completedAt = at;
        status = RideStatus.COMPLETED;

        record(at, "Payment successful via " + method.method() + "; ride completed");
    }

    public void cancel(CancellationReason reason, Party party,
                       Money fee, LocalDateTime at)
            throws InvalidRideStatusException {

        if (!status.canBeCancelled()) {
            throw new InvalidRideStatusException(
                    "Ride cannot be cancelled in status " + status
            );
        }

        if (reason == null || party == null || fee == null || at == null ||
                !reason.canBeUsedBy(party)) {
            throw new IllegalArgumentException(
                    "Invalid cancellation details"
            );
        }

        this.cancellationReason = reason;
        this.cancellationFee = fee;
        this.status = RideStatus.CANCELLED;

        record(at, "Cancelled (" + reason + "), fee " + fee);
    }

    public double actualDistanceKm() {
        double total = 0;
        for (int i = 1; i < travelledLocations.size(); i++) {
            total += travelledLocations.get(i - 1)
                    .distanceTo(travelledLocations.get(i));
        }
        return total;
    }

    public String timelineAsText() {
        StringBuilder result = new StringBuilder();
        for (TimelineEntry entry : timeline) {
            result.append(entry).append("\n");
        }
        return result.toString();
    }

    @Override
    public final boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Ride)) return false;
        Ride other = (Ride) obj;
        return id.equals(other.id);
    }

    @Override
    public final int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Ride{id='" + id + "', status=" + status + ", customer=" + request.getCustomer().getName() + "}";
    }
}
