
package com.ridehailing.model.vehicle;

public abstract class Cab extends Vehicle {

    public Cab(String registrationNumber, String model) {
        super(registrationNumber, model);
    }

    public Cab(String registrationNumber, String model, String colour) {
        super(registrationNumber, model, colour);
    }

    @Override
    public double averageSpeedKmph() {
        return 40;
    }

    @Override
    public double peakSpeedKmph() {
        return 32;
    }

    public abstract int luggageCapacity();

    public boolean hasAirConditioning() {
        return true;
    }

    @Override
    public String toString() {
        return "Cab{" +
                super.toString() +
                ", luggageCapacity=" + luggageCapacity() +
                ", airConditioning=" + hasAirConditioning() +
                '}';
    }
}
