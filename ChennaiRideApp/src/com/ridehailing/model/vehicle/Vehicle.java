
package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
import java.util.Objects;

public abstract class Vehicle {

    private final String registrationNumber;
    private final String model;
    private final String colour;

    // Constructor 1: default colour is White
    public Vehicle(String registrationNumber, String model) {
        this(registrationNumber, model, "White");
    }

    // Constructor 2: custom colour
    public Vehicle(String registrationNumber, String model, String colour) {

        if (registrationNumber == null ||
            !registrationNumber.matches("TN-\\d{2}-[A-Z]{1,2}-\\d{4}")) {
            throw new IllegalArgumentException(
                "Invalid Tamil Nadu vehicle registration number"
            );
        }

        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Model cannot be empty");
        }

        if (colour == null || colour.isBlank()) {
            throw new IllegalArgumentException("Colour cannot be empty");
        }

        this.registrationNumber = registrationNumber;
        this.model = model;
        this.colour = colour;
    }

    // Getters
    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public String getModel() {
        return model;
    }

    public String getColour() {
        return colour;
    }

    // Abstract methods: implemented by child classes
    public abstract VehicleType getType();

    public abstract Money baseFare();

    public abstract Money perKmRate();

    public abstract Money perMinuteRate();

    public abstract Money minimumFare();

    public abstract int seatCapacity();

    public abstract double averageSpeedKmph();

    public abstract double peakSpeedKmph();

    // Shared fare calculation for every vehicle
    public final Money calculateBaseFare(double distanceKm, long minutes) {

        if (!Double.isFinite(distanceKm) || distanceKm < 0 || minutes < 0) {
            throw new IllegalArgumentException("Invalid trip details");
        }

        Money fare = baseFare()
                .plus(perKmRate().times(distanceKm))
                .plus(perMinuteRate().times(minutes));

        return fare.max(minimumFare());
    }

    // Calculate estimated travel time
    public final long travelMinutes(
            double distanceKm,
            boolean peakHour,
            boolean congestedZone) {

        if (!Double.isFinite(distanceKm) || distanceKm < 0) {
            throw new IllegalArgumentException("Invalid distance");
        }

        if (distanceKm == 0) {
            return 1;
        }

        double speed = peakHour ? peakSpeedKmph() : averageSpeedKmph();

        if (peakHour && congestedZone) {
            speed *= 0.60;
        }

        if (!Double.isFinite(speed) || speed <= 0) {
            throw new IllegalStateException("Invalid vehicle speed");
        }

        double minutes = (distanceKm / speed) * 60;

        return Math.max(1, (long) Math.ceil(minutes));
    }

    // Vehicles are equal when registration numbers match
    @Override
    public final boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Vehicle)) return false;

        Vehicle other = (Vehicle) obj;

        return registrationNumber.equals(other.registrationNumber);
    }

    @Override
    public final int hashCode() {
        return Objects.hash(registrationNumber);
    }

    @Override
    public String toString() {
        return "Vehicle{" +
                "registrationNumber='" + registrationNumber + '\'' +
                ", model='" + model + '\'' +
                ", colour='" + colour + '\'' +
                '}';
    }
}
