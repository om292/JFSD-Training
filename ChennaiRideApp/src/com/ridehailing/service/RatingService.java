
package com.ridehailing.service;

import com.ridehailing.model.user.Customer;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.exception.InvalidRideStatusException;

import java.util.*;

public class RatingService {

    private final Set<String> customerRatedRides = new HashSet<>();
    private final Set<String> captainRatedRides = new HashSet<>();

    // Customer rates the captain.
    public void rateCaptain(Ride ride,
                            Customer customer,
                            int stars)
            throws InvalidRideStatusException {

        validateRide(ride);

        if (customer == null ||
                !ride.getRequest().getCustomer().equals(customer)) {
            throw new IllegalArgumentException(
                    "Only the ride's customer can rate the captain");
        }

        validateStars(stars);

        if (customerRatedRides.contains(ride.getId())) {
            throw new IllegalStateException(
                    "Customer has already rated this ride");
        }

        Captain captain = ride.getCaptain();

        if (captain == null) {
            throw new IllegalStateException(
                    "Ride has no assigned captain");
        }

        captain.receiveRating(stars);
        customerRatedRides.add(ride.getId());

        System.out.println(
                "Captain " + captain.getId() +
                " received " + stars + " stars");
    }

    // Captain rates the customer.
    public void rateCustomer(Ride ride,
                             Captain captain,
                             int stars)
            throws InvalidRideStatusException {

        validateRide(ride);

        if (captain == null ||
                !captain.equals(ride.getCaptain())) {
            throw new IllegalArgumentException(
                    "Only the ride's captain can rate the customer");
        }

        validateStars(stars);

        if (captainRatedRides.contains(ride.getId())) {
            throw new IllegalStateException(
                    "Captain has already rated this ride");
        }

        Customer customer = ride.getRequest().getCustomer();

        customer.receiveRating(stars);
        captainRatedRides.add(ride.getId());

        System.out.println(
                "Customer " + customer.getId() +
                " received " + stars + " stars");
    }

    private void validateRide(Ride ride)
            throws InvalidRideStatusException {

        if (ride == null) {
            throw new IllegalArgumentException("Ride cannot be null");
        }

        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new InvalidRideStatusException(
                    "Only completed rides can be rated");
        }
    }

    private void validateStars(int stars) {

        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5");
        }
    }

    // Captain leaderboard.
    public List<Captain> leaderboard(
            Collection<Captain> captains) {

        if (captains == null) {
            throw new IllegalArgumentException(
                    "Captain collection cannot be null");
        }

        List<Captain> result = new ArrayList<>(captains);

        result.sort(
                Comparator.comparingDouble(
                        Captain::getAverageRating
                ).reversed().thenComparing(
                        Comparator.comparingInt(
                                Captain::getRatingCount
                        ).reversed()
                )
        );

        return Collections.unmodifiableList(result);
    }

    // Captains with average below 4.0 and at least 5 ratings.
    public List<Captain> flaggedCaptains(
            Collection<Captain> captains) {

        if (captains == null) {
            throw new IllegalArgumentException(
                    "Captain collection cannot be null");
        }

        List<Captain> flagged = new ArrayList<>();

        for (Captain captain : captains) {

            if (captain.isFlagged()) {
                flagged.add(captain);
            }
        }

        return Collections.unmodifiableList(flagged);
    }

    // Print leaderboard.
    public void printLeaderboard(
            Collection<Captain> captains) {

        System.out.println("\n========== CAPTAIN LEADERBOARD ==========");

        int rank = 1;

        for (Captain captain : leaderboard(captains)) {

            System.out.printf(
                    "%d. %s | Average: %.2f | Ratings: %d%n",
                    rank++,
                    captain.getName(),
                    captain.getAverageRating(),
                    captain.getRatingCount()
            );
        }

        System.out.println("=========================================");
    }

    // Print flagged captains.
    public void printFlaggedCaptains(
            Collection<Captain> captains) {

        System.out.println("\n========== FLAGGED CAPTAINS ==========");

        List<Captain> flagged = flaggedCaptains(captains);

        if (flagged.isEmpty()) {
            System.out.println("No flagged captains.");
        } else {
            for (Captain captain : flagged) {
                System.out.printf(
                        "%s | Average: %.2f | Ratings: %d%n",
                        captain.getName(),
                        captain.getAverageRating(),
                        captain.getRatingCount()
                );
            }
        }

        System.out.println("======================================");
    }
}
