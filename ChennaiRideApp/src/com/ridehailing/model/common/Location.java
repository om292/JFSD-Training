
package com.ridehailing.model.common;

import java.util.Objects;

public final class Location {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final String name;
    private final double latitude;
    private final double longitude;

    // Constructor
    public Location(String name, double latitude, double longitude) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name cannot be empty");
        }

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Invalid latitude");
        }

        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid longitude");
        }

        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters
    public String getName() {
        return name;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    // Calculate distance using Haversine formula
    public double distanceTo(Location other) {

        Objects.requireNonNull(other, "Destination cannot be null");

        double lat1 = Math.toRadians(this.latitude);
        double lat2 = Math.toRadians(other.latitude);

        double deltaLat = Math.toRadians(other.latitude - this.latitude);
        double deltaLon = Math.toRadians(other.longitude - this.longitude);

        double a = Math.pow(Math.sin(deltaLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.pow(Math.sin(deltaLon / 2), 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return EARTH_RADIUS_KM * c;
    }

    // Check distance in kilometres
    public boolean isWithinKm(Location other, double km) {

        if (!Double.isFinite(km) || km < 0) {
            throw new IllegalArgumentException("Invalid distance");
        }

        return distanceTo(other) <= km;
    }

    // Check distance in metres
    public boolean isWithinMeters(Location other, double meters) {

        if (!Double.isFinite(meters) || meters < 0) {
            throw new IllegalArgumentException("Invalid distance");
        }

        return distanceTo(other) * 1000 <= meters;
    }

    // Create an intermediate location
    public Location pointTowards(
            Location destination,
            double fraction,
            String newName) {

        Objects.requireNonNull(destination, "Destination cannot be null");

        if (!Double.isFinite(fraction) || fraction < 0 || fraction > 1) {
            throw new IllegalArgumentException(
                    "Fraction must be between 0 and 1"
            );
        }

        double newLatitude = this.latitude
                + (destination.latitude - this.latitude) * fraction;

        double newLongitude = this.longitude
                + (destination.longitude - this.longitude) * fraction;

        return new Location(newName, newLatitude, newLongitude);
    }

    // Compare locations using coordinates
    @Override
    public boolean equals(Object obj) {

        if (this == obj) return true;

        if (!(obj instanceof Location)) return false;

        Location other = (Location) obj;

        return Double.compare(latitude, other.latitude) == 0
                && Double.compare(longitude, other.longitude) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(latitude, longitude);
    }

    @Override
    public String toString() {

        return "Location{" +
                "name='" + name + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                '}';
    }
}
