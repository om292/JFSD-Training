package com.ridehailing.service;

import com.ridehailing.exception.*;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.user.User;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.notification.NotificationLog;
import com.ridehailing.notification.Notifier;
import com.ridehailing.notification.RideEvent;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

public class RideService {

    private final CaptainService captainService;
    private final MatchingService matchingService;
    private final FareService fareService;
    private final PaymentService paymentService;
    private final EarningsService earningsService;
    private final List<Notifier> notifiers;
    private final NotificationLog notificationLog;

    private final List<Ride> rides = new ArrayList<>();

    public RideService(CaptainService captainService,
                       MatchingService matchingService,
                       FareService fareService,
                       PaymentService paymentService) {
        this(captainService, matchingService, fareService, paymentService,
                new EarningsService(), List.of(), new NotificationLog());
    }

    public RideService(CaptainService captainService,
                       MatchingService matchingService,
                       FareService fareService,
                       PaymentService paymentService,
                       EarningsService earningsService,
                       List<Notifier> notifiers,
                       NotificationLog notificationLog) {

        this.captainService = Objects.requireNonNull(captainService);
        this.matchingService = Objects.requireNonNull(matchingService);
        this.fareService = Objects.requireNonNull(fareService);
        this.paymentService = Objects.requireNonNull(paymentService);
        this.earningsService = Objects.requireNonNull(earningsService);
        this.notifiers = List.copyOf(Objects.requireNonNull(notifiers));
        this.notificationLog = Objects.requireNonNull(notificationLog);
    }

    private void publish(User recipient, RideEvent event, String message) {
        notificationLog.add(recipient, event, message);
        for (Notifier notifier : notifiers) {
            if (notifier.handles(event)) {
                notifier.notify(recipient, event, message);
            }
        }
    }

    public List<FareEstimate> estimateAll(Location pickup, Location drop, LocalDateTime now)
            throws OutOfServiceAreaException, InvalidBookingException {
        ServiceArea.validateTrip(pickup, drop);
        double distance = pickup.distanceTo(drop);
        if (distance < 0.5 || distance > 60) {
            throw new InvalidBookingException("Trip distance must be between 0.5 and 60 km");
        }

        boolean peak = ServiceArea.isPeakHour(now.toLocalTime());
        boolean hotspot = ServiceArea.isHotspot(pickup);
        boolean congested = ServiceArea.isCongestedZone(pickup);
        int openRequests = countOpenRequestsNear(pickup);

        List<FareEstimate> estimates = new ArrayList<>();
        for (VehicleType type : VehicleType.values()) {
            Vehicle sample = findVehicleForType(type);
            if (sample == null) {
                continue;
            }
            int freeCaptains = countFreeCaptainsNear(type, pickup, now);
            double surge = fareService.calculateSurge(peak, hotspot, openRequests, freeCaptains);
            long minutes = sample.travelMinutes(distance, peak, congested);
            Money baseFare = sample.calculateBaseFare(distance, minutes);
            Money estimatedTotal = baseFare.times(surge);
            estimates.add(new FareEstimate(baseFare, surge, estimatedTotal, (int) minutes, distance));
        }
        return estimates;
    }

    // 1. Default payment method: CASH
    public Ride bookRide(Customer customer,
                         Location pickup,
                         Location drop,
                         VehicleType vehicleType,
                         int passengers,
                         LocalDateTime now)
            throws RideHailingException {

        return bookRide(customer, pickup, drop, vehicleType,
                passengers, PaymentMethod.CASH, null, now);
    }

    // 2. Booking with payment method
    public Ride bookRide(Customer customer,
                         Location pickup,
                         Location drop,
                         VehicleType vehicleType,
                         int passengers,
                         PaymentMethod method,
                         LocalDateTime now)
            throws RideHailingException {

        return bookRide(customer, pickup, drop, vehicleType,
                passengers, method, null, now);
    }

    // 3. Booking with payment method and coupon
    public Ride bookRide(Customer customer,
                         Location pickup,
                         Location drop,
                         VehicleType vehicleType,
                         int passengers,
                         PaymentMethod method,
                         String coupon,
                         LocalDateTime now)
            throws RideHailingException {

        Objects.requireNonNull(customer);
        Objects.requireNonNull(pickup);
        Objects.requireNonNull(drop);
        Objects.requireNonNull(vehicleType);
        Objects.requireNonNull(method);
        Objects.requireNonNull(now);

        ServiceArea.validateTrip(pickup, drop);

        double distance = pickup.distanceTo(drop);
        if (distance < 0.5 || distance > 60) {
            throw new InvalidBookingException(
                    "Trip distance must be between 0.5 and 60 km");
        }

        // Check existing rides for active or pending payment
        for (Ride existing : rides) {
            if (!existing.getRequest().getCustomer().equals(customer)) {
                continue;
            }
            if (existing.getStatus() == RideStatus.PAYMENT_PENDING) {
                throw new PaymentPendingException(
                        "Please clear your pending payment first (" + existing.getId() + ")");
            }
            if (existing.getStatus().isActive()) {
                throw new ActiveRideExistsException(
                        "Customer already has an active ride (" + existing.getId() + ")");
            }
        }

        if (!vehicleType.canCarry(passengers)) {
            throw new InvalidBookingException(
                    "Vehicle " + vehicleType.getDisplayName() + " cannot carry " + passengers + " passengers");
        }

        if (customer.getLocation().distanceTo(pickup) > 1.0) {
            throw new InvalidBookingException(
                    "Pickup must be within 1 km of customer location");
        }

        if (coupon != null && !coupon.isBlank()) {
            if (!coupon.equalsIgnoreCase("FIRSTRIDE") || customer.hasUsedCoupon(coupon)) {
                throw new InvalidBookingException("Invalid or already used coupon: " + coupon);
            }
        }

        Vehicle vehicle = findVehicleForType(vehicleType);
        if (vehicle == null) {
            throw new NoCaptainAvailableException("No registered vehicle for " + vehicleType);
        }

        boolean peak = ServiceArea.isPeakHour(now.toLocalTime());
        boolean hotspot = ServiceArea.isHotspot(pickup);
        boolean congested = ServiceArea.isCongestedZone(pickup);

        int openRequests = countOpenRequestsNear(pickup);
        int freeCaptains = countFreeCaptainsNear(vehicleType, pickup, now);
        double surge = fareService.calculateSurge(peak, hotspot, openRequests, freeCaptains);

        long minutes = vehicle.travelMinutes(distance, peak, congested);
        Money baseFare = vehicle.calculateBaseFare(distance, minutes);
        Money estimatedTotal = baseFare.times(surge);

        FareEstimate estimate = new FareEstimate(
                baseFare, surge, estimatedTotal, (int) Math.max(1, minutes), distance);

        RideRequest request = new RideRequest(
                customer, pickup, drop, vehicleType, passengers, method, coupon, now);

        Ride ride = new Ride(request, surge, estimate);
        rides.add(ride);
        publish(customer, RideEvent.RIDE_REQUESTED,
                "Ride " + ride.getId() + " requested from " + pickup.getName() + " to " + drop.getName());

        try {
            Captain assigned = matchingService.dispatch(ride, captainService.getAllCaptains(), now);
            customer.addRideToHistory(ride.getId());
            if (coupon != null && !coupon.isBlank()) {
                customer.useCoupon(coupon);
            }
            publish(customer, RideEvent.CAPTAIN_ASSIGNED,
                    "Captain " + assigned.getName() + " assigned for " + ride.getId());
            publish(assigned, RideEvent.CAPTAIN_ASSIGNED,
                    "New ride " + ride.getId() + " assigned: pickup at " + pickup.getName());
            return ride;
        } catch (NoCaptainAvailableException e) {
            publish(customer, RideEvent.RIDE_CANCELLED,
                    "Ride " + ride.getId() + " cancelled: " + e.getMessage());
            throw e;
        }
    }

    public void markCaptainArrived(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        Captain captain = ride.getCaptain();
        if (captain != null) {
            captain.reachPickup(ride.getRequest().getPickup());
        }
        ride.markArrived(at);

        publish(ride.getRequest().getCustomer(), RideEvent.CAPTAIN_ARRIVED,
                "Captain " + captain.getName() + " has arrived at " + ride.getRequest().getPickup().getName());
        publish(captain, RideEvent.CAPTAIN_ARRIVED,
                "Arrived at pickup for " + ride.getId());
    }

    public void startRide(Ride ride, String enteredOtp, LocalDateTime at)
            throws InvalidRideStatusException, InvalidOtpException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        Captain captain = ride.getCaptain();
        boolean peak = ServiceArea.isPeakHour(at.toLocalTime());
        boolean congested = ServiceArea.isCongestedZone(ride.getRequest().getPickup());
        double dist = ride.getRequest().getPickup().distanceTo(ride.getPlannedDrop());
        int estMinutes = (int) captain.getVehicle().travelMinutes(dist, peak, congested);

        try {
            ride.start(enteredOtp, at, estMinutes);
            publish(ride.getRequest().getCustomer(), RideEvent.RIDE_STARTED,
                    "Ride " + ride.getId() + " started towards " + ride.getPlannedDrop().getName());
            publish(captain, RideEvent.RIDE_STARTED,
                    "Trip started for " + ride.getId());
        } catch (InvalidOtpException e) {
            if (ride.getStatus() == RideStatus.CANCELLED && captain != null) {
                captain.releaseFromRide(ride.getCurrentLocation());
                publish(ride.getRequest().getCustomer(), RideEvent.RIDE_CANCELLED,
                        "Ride " + ride.getId() + " auto-cancelled after 3 wrong OTPs (Fee: ₹0.00)");
                publish(captain, RideEvent.RIDE_CANCELLED,
                        "Ride " + ride.getId() + " cancelled due to 3 wrong OTP attempts");
            }
            throw e;
        }
    }

    public void changeDestination(Ride ride, Location newDrop, LocalDateTime at)
            throws InvalidRideStatusException, OutOfServiceAreaException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(newDrop);
        Objects.requireNonNull(at);

        if (!ServiceArea.isInside(newDrop)) {
            throw new OutOfServiceAreaException("New destination is outside Chennai Metro: " + newDrop.getName());
        }
        double remDist = ride.getCurrentLocation().distanceTo(newDrop);
        boolean peak = ServiceArea.isPeakHour(at.toLocalTime());
        boolean congested = ServiceArea.isCongestedZone(ride.getCurrentLocation());
        int remMinutes = (int) ride.getCaptain().getVehicle().travelMinutes(remDist, peak, congested);

        ride.changeDestination(newDrop, at, remMinutes);
    }

    public void endRideEarly(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        ride.endEarly(at);
        ride.getCaptain().finishRide(ride.getCurrentLocation(), at);
    }

    public void reachDestination(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        ride.reachDestination(at);
        ride.getCaptain().finishRide(ride.getPlannedDrop(), at);
    }

    public Money cancelByCustomer(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        Customer customer = ride.getRequest().getCustomer();
        Captain captain = ride.getCaptain();

        Money fee = Money.ZERO;
        if (ride.getStatus() == RideStatus.CAPTAIN_ARRIVED) {
            fee = ride.getRequest().getVehicleType().getLateCancelFee();
        } else if (ride.getStatus() == RideStatus.CAPTAIN_ASSIGNED && ride.getAssignedAt() != null) {
            long minsSinceAssign = Duration.between(ride.getAssignedAt(), at).toMinutes();
            if (minsSinceAssign > 2) {
                fee = ride.getRequest().getVehicleType().getLateCancelFee();
            }
        }

        ride.cancel(CancellationReason.CUSTOMER_CHANGED_PLANS, Party.CUSTOMER, fee, at);

        if (captain != null) {
            captain.releaseFromRide(captain.getLocation());
            if (!fee.isZero()) {
                customer.addOutstandingFee(new OutstandingFee(
                        ride.getId(), captain, fee, "Late cancellation fee", at));
            }
            publish(captain, RideEvent.RIDE_CANCELLED,
                    "Customer cancelled " + ride.getId() + (fee.isZero() ? "" : " (late fee " + fee + ")"));
        }

        publish(customer, RideEvent.RIDE_CANCELLED,
                "Ride " + ride.getId() + " cancelled (Fee: " + fee + ")");
        return fee;
    }

    public Money cancelByCaptainNoShow(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        if (ride.getStatus() != RideStatus.CAPTAIN_ARRIVED || ride.getArrivedAt() == null) {
            throw new InvalidRideStatusException("Captain can report no-show only after arriving at pickup");
        }

        long waitedMinutes = Duration.between(ride.getArrivedAt(), at).toMinutes();
        if (waitedMinutes < 5) {
            throw new IllegalStateException("Captain must wait at least 5 minutes before reporting no-show");
        }

        Captain captain = ride.getCaptain();
        Customer customer = ride.getRequest().getCustomer();
        Money fee = ride.getRequest().getVehicleType().getNoShowFee();

        ride.cancel(CancellationReason.CUSTOMER_NO_SHOW, Party.CAPTAIN, fee, at);
        captain.releaseFromRide(ride.getRequest().getPickup());
        customer.addOutstandingFee(new OutstandingFee(
                ride.getId(), captain, fee, "Customer no-show fee", at));

        publish(customer, RideEvent.RIDE_CANCELLED,
                "Ride " + ride.getId() + " cancelled as no-show (Fee " + fee + " added to next ride)");
        publish(captain, RideEvent.RIDE_CANCELLED,
                "No-show confirmed for " + ride.getId() + " (Fee: " + fee + ")");
        return fee;
    }

    public Captain cancelByCaptainAndReassign(Ride ride, LocalDateTime at)
            throws InvalidRideStatusException, CaptainBusyException, NoCaptainAvailableException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(at);

        Captain oldCaptain = ride.getCaptain();
        if (oldCaptain == null) {
            throw new InvalidRideStatusException("No captain assigned to cancel");
        }

        matchingService.excludeCaptain(ride.getId(), oldCaptain.getId());
        oldCaptain.releaseFromRide(oldCaptain.getLocation());
        ride.returnToMatching(at, "Captain " + oldCaptain.getName() + " cancelled; re-matching");

        try {
            Captain next = matchingService.dispatch(ride, captainService.getAllCaptains(), at);
            publish(ride.getRequest().getCustomer(), RideEvent.CAPTAIN_ASSIGNED,
                    "Captain " + next.getName() + " reassigned to " + ride.getId());
            return next;
        } catch (NoCaptainAvailableException e) {
            publish(ride.getRequest().getCustomer(), RideEvent.RIDE_CANCELLED,
                    "Ride " + ride.getId() + " cancelled after captain cancellation: " + e.getMessage());
            throw e;
        }
    }

    // Generate and attach the final fare receipt.
    public FareReceipt generateReceipt(Ride ride, LocalDateTime now) {
        if (ride.getReceipt() != null) {
            return ride.getReceipt();
        }

        Vehicle vehicle = ride.getCaptain().getVehicle();
        double distance = ride.actualDistanceKm();
        if (distance <= 0) {
            distance = ride.getFareEstimate().getDistanceKm();
        }

        long actualMinutes = ride.getActualTripMinutes();
        long waitingMinutes = ride.getWaitingMinutes();

        LocalDateTime startTime = ride.getStartedAt() != null ? ride.getStartedAt() : now;
        int startHour = startTime.getHour();
        boolean nightRide = startHour >= 23 || startHour < 5;

        Money previousFees = ride.getRequest().getCustomer().getOutstandingFees();

        FareReceipt receipt = fareService.generateReceipt(
                vehicle,
                distance,
                actualMinutes,
                waitingMinutes,
                ride.getSurgeMultiplier(),
                nightRide,
                ride.getRequest().getCoupon(),
                previousFees
        );

        ride.attachReceipt(receipt);
        return receipt;
    }

    public PaymentStatus payForRide(Ride ride, Payable payment, LocalDateTime now)
            throws RideHailingException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(payment);
        Objects.requireNonNull(now);

        if (ride.getStatus() == RideStatus.COMPLETED) {
            throw new InvalidRideStatusException("Ride has already been paid");
        }

        if (ride.getStatus() != RideStatus.IN_PROGRESS && ride.getStatus() != RideStatus.PAYMENT_PENDING) {
            throw new InvalidRideStatusException("Ride must be in progress or payment pending");
        }

        FareReceipt receipt = generateReceipt(ride, now);
        System.out.println(receipt);

        try {
            PaymentStatus result = paymentService.processPayment(payment, receipt.getTotal());
            if (result == PaymentStatus.SUCCESS) {
                finalizeSuccessfulPayment(ride, payment, now);
            } else {
                handleFailedPayment(ride, now, payment.resultMessage());
            }
            return result;
        } catch (InsufficientWalletBalanceException e) {
            handleFailedPayment(ride, now, e.getMessage());
            throw e;
        }
    }

    // Backward-compatible 4-arg overload
    public PaymentStatus payForRide(Ride ride, Payable payment, Money ignoredAmount, LocalDateTime now)
            throws RideHailingException {
        Objects.requireNonNull(ignoredAmount);
        return payForRide(ride, payment, now);
    }

    public PaymentStatus retryPayment(Ride ride, Payable newPayment, LocalDateTime now)
            throws RideHailingException {
        Objects.requireNonNull(ride);
        Objects.requireNonNull(newPayment);
        Objects.requireNonNull(now);

        if (ride.getStatus() != RideStatus.PAYMENT_PENDING) {
            throw new InvalidRideStatusException("Ride is not waiting for payment");
        }

        FareReceipt receipt = ride.getReceipt();
        if (receipt == null) {
            throw new IllegalStateException("Fare receipt is missing");
        }

        try {
            PaymentStatus result = paymentService.retryPayment(newPayment, receipt.getTotal());
            if (result == PaymentStatus.SUCCESS) {
                finalizeSuccessfulPayment(ride, newPayment, now);
            } else {
                handleFailedPayment(ride, now, newPayment.resultMessage());
            }
            return result;
        } catch (InsufficientWalletBalanceException e) {
            handleFailedPayment(ride, now, e.getMessage());
            throw e;
        }
    }

    // Backward-compatible 4-arg overload
    public PaymentStatus retryPayment(Ride ride, Payable newPayment, Money ignoredAmount, LocalDateTime now)
            throws RideHailingException {
        Objects.requireNonNull(ignoredAmount);
        return retryPayment(ride, newPayment, now);
    }

    private void finalizeSuccessfulPayment(Ride ride, Payable payment, LocalDateTime now)
            throws InvalidRideStatusException {
        Customer customer = ride.getRequest().getCustomer();
        ride.complete(payment, now);
        customer.completeTripAt(ride.getCurrentLocation());

        List<OutstandingFee> settledFees = customer.clearOutstandingFees();
        earningsService.recordPayment(ride, payment, settledFees, now);

        publish(customer, RideEvent.PAYMENT_SUCCESS,
                "Payment of " + ride.getReceipt().getTotal() + " succeeded via " + payment.method());
        publish(customer, RideEvent.RIDE_COMPLETED,
                "Ride " + ride.getId() + " completed");
        publish(ride.getCaptain(), RideEvent.RIDE_COMPLETED,
                "Ride " + ride.getId() + " completed (" + payment.method() + ")");
    }

    private void handleFailedPayment(Ride ride, LocalDateTime now, String reason)
            throws InvalidRideStatusException {
        ride.markPaymentPending(now);
        publish(ride.getRequest().getCustomer(), RideEvent.PAYMENT_FAILED,
                "Payment failed for " + ride.getId() + ": " + reason);
    }

    private Vehicle findVehicleForType(VehicleType type) {
        for (Captain captain : captainService.getAllCaptains()) {
            if (captain.getVehicle().getType() == type) {
                return captain.getVehicle();
            }
        }
        return null;
    }

    private int countOpenRequestsNear(Location pickup) {
        int count = 0;
        for (Ride r : rides) {
            if (r.getStatus().isActive() && r.getRequest().getPickup().isWithinKm(pickup, 3.0)) {
                count++;
            }
        }
        return count;
    }

    private int countFreeCaptainsNear(VehicleType type, Location pickup, LocalDateTime now) {
        int count = 0;
        for (Captain c : captainService.getAvailableCaptains(type)) {
            if (c.getLocation().isWithinKm(pickup, 7.5)
                    && (c.getLastDropTime() == null || !c.getLastDropTime().isAfter(now))) {
                count++;
            }
        }
        return count;
    }

    public Ride findRideById(String rideId) {
        for (Ride ride : rides) {
            if (ride.getId().equals(rideId)) {
                return ride;
            }
        }
        return null;
    }

    public List<Ride> getAllRides() {
        return Collections.unmodifiableList(rides);
    }

    public List<Ride> getCustomerRides(Customer customer) {
        List<Ride> result = new ArrayList<>();
        for (Ride ride : rides) {
            if (ride.getRequest().getCustomer().equals(customer)) {
                result.add(ride);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public int getTotalRides() {
        return rides.size();
    }
}
