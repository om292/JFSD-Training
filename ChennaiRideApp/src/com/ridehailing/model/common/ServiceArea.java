
package com.ridehailing.model.common;

import java.time.LocalTime;
import com.ridehailing.exception.OutOfServiceAreaException;

public final class ServiceArea {

    private ServiceArea() {}

    private static final double MIN_LAT = 12.80;
    private static final double MAX_LAT = 13.20;

    private static final double MIN_LON = 80.00;
    private static final double MAX_LON = 80.32;

    // Check whether location is inside Chennai Metro
    public static boolean isInside(Location location) {

        return location.getLatitude() >= MIN_LAT
                && location.getLatitude() <= MAX_LAT
                && location.getLongitude() >= MIN_LON
                && location.getLongitude() <= MAX_LON;
    }

    // Validate pickup and drop
    public static void validateTrip(
            Location pickup,
            Location drop)
            throws OutOfServiceAreaException {

        if (!isInside(pickup) || !isInside(drop)) {
            throw new OutOfServiceAreaException(
                    "Pickup or destination is outside Chennai Metro"
            );
        }
    }

    // Check hotspot within 1.5 km
    public static boolean isHotspot(Location location) {

        return location.isWithinKm(ChennaiPlaces.CHENNAI_CENTRAL, 1.5)
                || location.isWithinKm(ChennaiPlaces.KOYAMBEDU, 1.5)
                || location.isWithinKm(ChennaiPlaces.CHENNAI_AIRPORT, 1.5);
    }

    // Check congested zone within 3 km
    public static boolean isCongestedZone(Location location) {

        return location.isWithinKm(ChennaiPlaces.T_NAGAR, 3)
                || location.isWithinKm(ChennaiPlaces.KOYAMBEDU, 3)
                || location.isWithinKm(ChennaiPlaces.PERUNGUDI, 3)
                || location.isWithinKm(ChennaiPlaces.SHOLINGANALLUR, 3);
    }

    // Check peak hours
    public static boolean isPeakHour(LocalTime time) {

        LocalTime morningStart = LocalTime.of(8, 0);
        LocalTime morningEnd = LocalTime.of(11, 0);

        LocalTime eveningStart = LocalTime.of(17, 0);
        LocalTime eveningEnd = LocalTime.of(21, 0);

        return (!time.isBefore(morningStart)
                    && time.isBefore(morningEnd))
                || (!time.isBefore(eveningStart)
                    && time.isBefore(eveningEnd));
    }
}
