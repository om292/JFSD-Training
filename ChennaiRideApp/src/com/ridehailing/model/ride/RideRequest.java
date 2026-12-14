
package com.ridehailing.model.ride;

import com.ridehailing.model.user.Customer;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.vehicle.VehicleType;

import java.time.LocalDateTime;

public final class RideRequest {

    private final Customer customer;
    private final Location pickup;
    private final Location drop;
    private final VehicleType vehicleType;
    private final int passengers;
    private final PaymentMethod paymentMethod;
    private final String coupon;
    private final LocalDateTime requestedAt;

    public RideRequest(Customer customer, Location pickup,
            Location drop, VehicleType vehicleType, int passengers,
            PaymentMethod paymentMethod, String coupon,
            LocalDateTime requestedAt) {

        if (customer == null || pickup == null || drop == null ||
            vehicleType == null || paymentMethod == null ||
            requestedAt == null) {
            throw new IllegalArgumentException("Ride details cannot be null");
        }

        if (passengers <= 0 || !vehicleType.canCarry(passengers)) {
            throw new IllegalArgumentException("Invalid passenger count");
        }

        this.customer = customer;
        this.pickup = pickup;
        this.drop = drop;
        this.vehicleType = vehicleType;
        this.passengers = passengers;
        this.paymentMethod = paymentMethod;
        this.coupon = coupon;
        this.requestedAt = requestedAt;
    }

    public Customer getCustomer() { return customer; }
    public Location getPickup() { return pickup; }
    public Location getDrop() { return drop; }
    public VehicleType getVehicleType() { return vehicleType; }
    public int getPassengers() { return passengers; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getCoupon() { return coupon; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
}
