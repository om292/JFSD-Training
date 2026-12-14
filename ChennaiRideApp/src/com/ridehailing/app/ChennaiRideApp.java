package com.ridehailing.app;

import com.ridehailing.check.SelfCheck;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;
import com.ridehailing.time.SimulatedClock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class ChennaiRideApp {

    public static void main(String[] args) {
        if (args != null && args.length > 0 && "--menu".equalsIgnoreCase(args[0])) {
            runInteractiveMode();
            return;
        }
        runSimulatedDay();
    }

    public static void runSimulatedDay() {
        try {
            System.out.println("==========================================");
            System.out.println("             CHENNAI RIDE APP");
            System.out.println("     One Working Day Simulation (Java 17)");
            System.out.println("==========================================");

            SimulatedClock clock = new SimulatedClock(LocalDateTime.of(2026, 12, 11, 8, 30));
            System.out.println("Starting simulated clock: " + clock.now());

            CustomerService customerService = new CustomerService();
            CaptainService captainService = new CaptainService();
            MatchingService matchingService = new MatchingService();
            FareService fareService = new FareService();
            PaymentService paymentService = new PaymentService();
            EarningsService earningsService = new EarningsService();
            RatingService ratingService = new RatingService();
            NotificationLog notificationLog = new NotificationLog();

            List<Notifier> notifiers = List.of(
                    new PushNotifier(),
                    new SmsNotifier(),
                    new WhatsAppNotifier()
            );

            RideService rideService = new RideService(
                    captainService, matchingService, fareService,
                    paymentService, earningsService, notifiers, notificationLog
            );

            ChennaiWorld world = new ChennaiWorld(customerService, captainService, clock.now());
            // Adjust Bala's opening dues slightly so Scenario 8 cash collection crosses Rs.500
            Captain bala = findCaptainByName(world, "Bala");
            if (bala != null && bala.getDuesOwed().isLessThan(Money.of(490))) {
                bala.addDues(Money.of(490).minus(bala.getDuesOwed()));
            }
            world.printWorld();

            // 1. FARE ESTIMATES (9:10 AM)
            clock.advanceTo(LocalDateTime.of(2026, 12, 11, 9, 10));
            scenario1FareEstimates(rideService, clock);

            // 2. HAPPY PATH (Priya: T. Nagar -> Tambaram, Bike, Wallet)
            clock.advanceTo(LocalDateTime.of(2026, 12, 11, 9, 20));
            Ride happyRide = scenario2HappyPath(world, rideService, matchingService, clock);

            // 3. REJECTIONS (Arun: Egmore -> Tambaram, Cab Economy; Ajith rejects <=5km, Vijay accepts)
            clock.advanceMinutes(10);
            Ride longCabRide = scenario3Rejections(world, rideService, matchingService, clock);

            // 4. LATE CANCELLATION (Karthik cancels 4 min after assignment -> Rs.30 fee carried forward)
            clock.advanceMinutes(10);
            scenario4LateCancel(world, rideService, clock);

            // 5. NO-SHOW (Meera no-show after 5 min wait -> Rs.25 fee carried forward to Ravi)
            clock.advanceMinutes(10);
            scenario5NoShow(world, rideService, clock);

            // 6. WRONG OTP TWICE THEN SUCCESS; THEN 3 WRONG OTPs AUTO-CANCEL
            clock.advanceMinutes(10);
            Ride otpRetryRide = scenario6WrongOtp(world, rideService, clock);

            // 7. CHANGE DESTINATION MID-TRIP & END EARLY
            clock.advanceMinutes(15);
            List<Ride> modifiedRides = scenario7ChangeDestAndEndEarly(world, rideService, clock);

            // 8. UPI FAILURE -> PAYMENT_PENDING -> BOOKING REFUSED -> RETRY WITH CASH
            clock.advanceMinutes(15);
            Ride upiRetryRide = scenario8UpiOutageAndRetry(world, rideService, clock);

            // 9. CASH DUES > Rs.500 -> BALA SKIPPED ON NEXT CASH RIDE, THEN SETTLES DUES
            clock.advanceMinutes(15);
            Ride cashAfterSkipRide = scenario9CashDuesLimit(world, rideService, matchingService, clock);

            // 10. NIGHT RIDE AT 11:30 PM WITH FIRSTRIDE COUPON
            clock.advanceTo(LocalDateTime.of(2026, 12, 11, 23, 30));
            Ride nightRide = scenario10NightRide(world, rideService, clock);

            // 11. RATINGS, LEADERBOARD & FLAGGED CAPTAINS
            scenario11Ratings(ratingService, world,
                    List.of(happyRide, longCabRide, otpRetryRide,
                            modifiedRides.get(0), modifiedRides.get(1),
                            upiRetryRide, cashAfterSkipRide, nightRide));

            // 12. END-OF-DAY REPORT & NOTIFICATION LOG
            System.out.println("\n========== SCENARIO 12: END-OF-DAY REPORT ==========");
            earningsService.printReport();
            notificationLog.printAll();

            System.out.println("\nTip: Run with --menu for the interactive console app.");
        } catch (Exception e) {
            System.out.println("Handled application failure cleanly: " + e.getMessage());
        }
    }

    private static void scenario1FareEstimates(RideService rideService, SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 1: FARE ESTIMATES (9:10 AM) ==========");
        Location pickup = ChennaiPlaces.EGMORE;
        Location drop = ChennaiPlaces.TAMBARAM;
        List<FareEstimate> estimates = rideService.estimateAll(pickup, drop, clock.now());
        VehicleType[] types = VehicleType.values();
        for (int i = 0; i < estimates.size() && i < types.length; i++) {
            FareEstimate e = estimates.get(i);
            System.out.printf(Locale.US,
                    "%-12s | %.2f km | ETA %2d min | Surge %.1fx | Base %-9s | Est %-9s%n",
                    types[i].getDisplayName(), e.getDistanceKm(),
                    e.getEstimatedMinutes(), e.getSurgeMultiplier(),
                    e.getBaseFare(), e.getEstimatedTotal());
        }
    }

    private static Ride scenario2HappyPath(ChennaiWorld world, RideService rideService,
                                           MatchingService matchingService, SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 2: HAPPY PATH (BIKE + WALLET) ==========");
        Customer priya = findCustomerByName(world, "Priya");
        Ride ride = rideService.bookRide(priya, ChennaiPlaces.T_NAGAR, ChennaiPlaces.TAMBARAM,
                VehicleType.BIKE, 1, PaymentMethod.WALLET, clock.now());
        printOfferLog(matchingService);

        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());

        clock.advanceMinutes(1);
        String otp = ride.revealOtpTo(priya);
        rideService.startRide(ride, otp, clock.now());

        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());
        rideService.payForRide(ride, new WalletPayment(priya), clock.now());

        System.out.println("\n--- Ride Timeline ---\n" + ride.timelineAsText());
        return ride;
    }

    private static Ride scenario3Rejections(ChennaiWorld world, RideService rideService,
                                            MatchingService matchingService, SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 3: REJECTIONS (SHORT-TRIP CAPTAIN) ==========");
        Customer arun = findCustomerByName(world, "Arun");
        Ride ride = rideService.bookRide(arun, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                VehicleType.CAB_ECONOMY, 2, PaymentMethod.WALLET, clock.now());
        printOfferLog(matchingService);

        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());

        clock.advanceMinutes(2);
        rideService.startRide(ride, ride.revealOtpTo(arun), clock.now());

        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());
        rideService.payForRide(ride, new WalletPayment(arun), clock.now());
        return ride;
    }

    private static void scenario4LateCancel(ChennaiWorld world, RideService rideService,
                                            SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 4: LATE CANCELLATION (4 MIN AFTER ASSIGN) ==========");
        Customer karthik = findCustomerByName(world, "Karthik");
        Ride ride = rideService.bookRide(karthik, ChennaiPlaces.KOYAMBEDU, ChennaiPlaces.EGMORE,
                VehicleType.AUTO, 1, PaymentMethod.CASH, clock.now());

        clock.advanceMinutes(4);
        Money fee = rideService.cancelByCustomer(ride, clock.now());
        System.out.println("Cancelled " + ride.getId() + " | Late fee charged to next ride: " + fee
                + " | Karthik outstanding fees: " + karthik.getOutstandingFees());
    }

    private static void scenario5NoShow(ChennaiWorld world, RideService rideService,
                                        SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 5: CUSTOMER NO-SHOW (5 MIN WAIT) ==========");
        Customer meera = findCustomerByName(world, "Meera");
        Ride ride = rideService.bookRide(meera, ChennaiPlaces.CHENNAI_CENTRAL, ChennaiPlaces.EGMORE,
                VehicleType.BIKE, 1, PaymentMethod.CASH, clock.now());

        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());

        clock.advanceMinutes(5);
        Money fee = rideService.cancelByCaptainNoShow(ride, clock.now());
        System.out.println("No-show on " + ride.getId() + " | Fee carried forward: " + fee
                + " | Credited captain on next ride: " + ride.getCaptain().getName());
    }

    private static Ride scenario6WrongOtp(ChennaiWorld world, RideService rideService,
                                          SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 6: OTP VERIFICATION & 3-FAIL AUTO-CANCEL ==========");
        Customer karthik = findCustomerByName(world, "Karthik");
        Ride ride = rideService.bookRide(karthik, ChennaiPlaces.KOYAMBEDU, ChennaiPlaces.T_NAGAR,
                VehicleType.AUTO, 1, PaymentMethod.WALLET, clock.now());

        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());

        String realOtp = ride.revealOtpTo(karthik);
        String wrongOtp = realOtp.equals("0000") ? "9999" : "0000";

        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                rideService.startRide(ride, wrongOtp, clock.now());
            } catch (InvalidOtpException e) {
                System.out.println("Attempt " + attempt + " caught cleanly: " + e.getMessage());
            }
        }
        clock.advanceMinutes(1);
        rideService.startRide(ride, realOtp, clock.now());
        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());
        // Collects Karthik's Rs.30 late-cancel fee from Scenario 4!
        rideService.payForRide(ride, new WalletPayment(karthik), clock.now());

        // Separate ride with 3 wrong OTPs -> auto-cancelled with Rs.0 fee
        clock.advanceMinutes(5);
        Customer meera = findCustomerByName(world, "Meera");
        Ride badOtpRide = rideService.bookRide(meera, ChennaiPlaces.CHENNAI_CENTRAL, ChennaiPlaces.T_NAGAR,
                VehicleType.BIKE, 1, PaymentMethod.CASH, clock.now());
        clock.advanceTo(badOtpRide.getEta());
        rideService.markCaptainArrived(badOtpRide, clock.now());
        String bWrong = badOtpRide.revealOtpTo(meera).equals("0000") ? "9999" : "0000";
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                rideService.startRide(badOtpRide, bWrong, clock.now());
            } catch (InvalidOtpException e) {
                System.out.println("3-OTP ride attempt " + attempt + ": " + e.getMessage());
            }
        }
        System.out.println("Bad OTP ride status: " + badOtpRide.getStatus()
                + " | Reason: " + badOtpRide.getCancellationReason()
                + " | Fee: " + badOtpRide.getCancellationFee());
        return ride;
    }

    private static List<Ride> scenario7ChangeDestAndEndEarly(ChennaiWorld world, RideService rideService,
                                                             SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 7: CHANGE DESTINATION & END EARLY ==========");
        // Part A: Meera (at Chennai Central) rides Bike -> Egmore, changes destination mid-trip to T. Nagar
        Customer meera = findCustomerByName(world, "Meera");
        Ride changeRide = rideService.bookRide(meera, ChennaiPlaces.CHENNAI_CENTRAL, ChennaiPlaces.CHROMEPET,
                VehicleType.BIKE, 1, PaymentMethod.WALLET, clock.now());
        clock.advanceTo(changeRide.getEta());
        rideService.markCaptainArrived(changeRide, clock.now());
        clock.advanceMinutes(1);
        rideService.startRide(changeRide, changeRide.revealOtpTo(meera), clock.now());

        clock.advanceMinutes(6);
        rideService.changeDestination(changeRide, ChennaiPlaces.T_NAGAR, clock.now());
        clock.advanceTo(changeRide.getExpectedDropTime());
        rideService.reachDestination(changeRide, clock.now());
        // Collects Meera's Rs.25 no-show fee from Scenario 5 for Ravi!
        rideService.payForRide(changeRide, new WalletPayment(meera), clock.now());

        // Part B: Priya (at Tambaram after Scenario 2) rides Cab Economy (Vijay is at Tambaram) and ends early
        clock.advanceMinutes(10);
        Customer priya = findCustomerByName(world, "Priya");
        Ride earlyRide = rideService.bookRide(priya, ChennaiPlaces.TAMBARAM, ChennaiPlaces.CHENNAI_AIRPORT,
                VehicleType.CAB_ECONOMY, 1, PaymentMethod.CASH, clock.now());
        clock.advanceTo(earlyRide.getEta());
        rideService.markCaptainArrived(earlyRide, clock.now());
        clock.advanceMinutes(1);
        rideService.startRide(earlyRide, earlyRide.revealOtpTo(priya), clock.now());

        clock.advanceMinutes(8);
        rideService.endRideEarly(earlyRide, clock.now());
        rideService.payForRide(earlyRide, new CashPayment(), clock.now());

        return List.of(changeRide, earlyRide);
    }

    private static Ride scenario8UpiOutageAndRetry(ChennaiWorld world, RideService rideService,
                                                   SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 8: UPI OUTAGE -> PAYMENT_PENDING -> RETRY CASH ==========");
        Customer divya = findCustomerByName(world, "Divya");
        Ride ride = rideService.bookRide(divya, ChennaiPlaces.PERUNGUDI, ChennaiPlaces.SHOLINGANALLUR,
                VehicleType.AUTO, 1, PaymentMethod.UPI, clock.now());
        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());
        clock.advanceMinutes(1);
        rideService.startRide(ride, ride.revealOtpTo(divya), clock.now());
        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());

        // Attempt UPI during outage
        rideService.payForRide(ride, new UpiPayment(true), clock.now());
        System.out.println("Status after failed UPI: " + ride.getStatus());

        // Try booking while PAYMENT_PENDING -> blocked
        try {
            rideService.bookRide(divya, ChennaiPlaces.SHOLINGANALLUR, ChennaiPlaces.PERUNGUDI,
                    VehicleType.AUTO, 1, PaymentMethod.CASH, clock.now());
        } catch (PaymentPendingException e) {
            System.out.println("New booking blocked as expected: " + e.getMessage());
        }

        // Retry with Cash -> succeeds (and pushes Bala's dues above Rs.500!)
        clock.advanceMinutes(2);
        rideService.retryPayment(ride, new CashPayment(), clock.now());
        System.out.println("Bala dues after cash collection: " + ride.getCaptain().getDuesOwed()
                + " (blocked for cash? " + ride.getCaptain().isBlockedForCashRides() + ")");
        return ride;
    }

    private static Ride scenario9CashDuesLimit(ChennaiWorld world, RideService rideService,
                                              MatchingService matchingService, SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 9: CASH DUES LIMIT (> Rs.500 SKIPPED) ==========");
        Customer divya = findCustomerByName(world, "Divya");
        // Divya is now at Sholinganallur; Bala is at Sholinganallur (blocked > Rs.500), Ganesh is at Sholinganallur
        Ride ride = rideService.bookRide(divya, ChennaiPlaces.SHOLINGANALLUR, ChennaiPlaces.PERUNGUDI,
                VehicleType.AUTO, 1, PaymentMethod.CASH, clock.now());
        printOfferLog(matchingService);

        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());
        clock.advanceMinutes(1);
        rideService.startRide(ride, ride.revealOtpTo(divya), clock.now());
        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());
        rideService.payForRide(ride, new CashPayment(), clock.now());

        Captain bala = findCaptainByName(world, "Bala");
        if (bala != null && bala.isBlockedForCashRides()) {
            System.out.println("Bala settling dues of " + bala.getDuesOwed() + "...");
            bala.settleDues();
            System.out.println("Bala dues after settlement: " + bala.getDuesOwed()
                    + " (blocked? " + bala.isBlockedForCashRides() + ")");
        }
        return ride;
    }

    private static Ride scenario10NightRide(ChennaiWorld world, RideService rideService,
                                            SimulatedClock clock)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 10: NIGHT RIDE (11:30 PM) + FIRSTRIDE COUPON ==========");
        // Karthik finished Scenario 6 at T. Nagar; Suresh finished Scenario 6 at T. Nagar
        Customer karthik = findCustomerByName(world, "Karthik");
        Ride ride = rideService.bookRide(karthik, ChennaiPlaces.T_NAGAR, ChennaiPlaces.CHENNAI_AIRPORT,
                VehicleType.AUTO, 1, PaymentMethod.WALLET, "FIRSTRIDE", clock.now());
        clock.advanceTo(ride.getEta());
        rideService.markCaptainArrived(ride, clock.now());
        clock.advanceMinutes(1);
        rideService.startRide(ride, ride.revealOtpTo(karthik), clock.now());
        clock.advanceTo(ride.getExpectedDropTime());
        rideService.reachDestination(ride, clock.now());
        rideService.payForRide(ride, new WalletPayment(karthik), clock.now());
        return ride;
    }

    private static void scenario11Ratings(RatingService ratingService, ChennaiWorld world,
                                          List<Ride> completedRides)
            throws RideHailingException {
        System.out.println("\n========== SCENARIO 11: RATINGS & LEADERBOARD ==========");
        int[] capRatings = {5, 5, 4, 5, 5, 3, 5, 4};
        int[] custRatings = {5, 4, 5, 5, 4, 4, 5, 5};
        for (int i = 0; i < completedRides.size(); i++) {
            Ride r = completedRides.get(i);
            if (r.getStatus() == RideStatus.COMPLETED) {
                ratingService.rateCaptain(r, r.getRequest().getCustomer(), capRatings[i % capRatings.length]);
                ratingService.rateCustomer(r, r.getCaptain(), custRatings[i % custRatings.length]);
            }
        }
        ratingService.printLeaderboard(world.getCaptains());
        ratingService.printFlaggedCaptains(world.getCaptains());
    }

    private static void printOfferLog(MatchingService matchingService) {
        System.out.println("--- Matching Offer Log ---");
        for (String entry : matchingService.getLastDispatchLog()) {
            System.out.println("  * " + entry);
        }
    }

    private static Customer findCustomerByName(ChennaiWorld world, String name) {
        for (Customer c : world.getCustomers()) {
            if (c.getName().equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    private static Captain findCaptainByName(ChennaiWorld world, String name) {
        for (Captain c : world.getCaptains()) {
            if (c.getName().equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    // ---------------------------------------------------------
    // BONUS: INTERACTIVE CONSOLE MENU (--menu)
    // ---------------------------------------------------------
    private static void runInteractiveMode() {
        try {
            SimulatedClock clock = new SimulatedClock(LocalDateTime.of(2026, 12, 11, 9, 0));
            CustomerService customerService = new CustomerService();
            CaptainService captainService = new CaptainService();
            MatchingService matchingService = new MatchingService();
            FareService fareService = new FareService();
            PaymentService paymentService = new PaymentService();
            EarningsService earningsService = new EarningsService();
            RatingService ratingService = new RatingService();
            NotificationLog notificationLog = new NotificationLog();

            RideService rideService = new RideService(
                    captainService, matchingService, fareService, paymentService,
                    earningsService,
                    List.of(new PushNotifier(), new SmsNotifier(), new WhatsAppNotifier()),
                    notificationLog
            );
            ChennaiWorld world = new ChennaiWorld(customerService, captainService, clock.now());

            Scanner sc = new Scanner(System.in);
            boolean running = true;
            while (running) {
                System.out.println("\n=== CHENNAI RIDE APP (INTERACTIVE MENU) ===");
                System.out.println("Current time: " + clock.now());
                System.out.println("1. Customer App");
                System.out.println("2. Captain App");
                System.out.println("3. Operations Dashboard");
                System.out.println("4. Clock Menu");
                System.out.println("5. Run SelfCheck (26 checks)");
                System.out.println("0. Exit");
                System.out.print("Select option: ");
                String choice = sc.nextLine().trim();
                try {
                    switch (choice) {
                        case "1" -> customerMenu(sc, world, rideService, ratingService, clock);
                        case "2" -> captainMenu(sc, world, rideService, ratingService, clock);
                        case "3" -> opsMenu(world, rideService, earningsService, ratingService, notificationLog);
                        case "4" -> clockMenu(sc, clock);
                        case "5" -> new SelfCheck().runAll();
                        case "0" -> running = false;
                        default -> System.out.println("Invalid option.");
                    }
                } catch (Exception e) {
                    System.out.println("Operation failed: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.out.println("Menu error: " + e.getMessage());
        }
    }

    private static void customerMenu(Scanner sc, ChennaiWorld world, RideService rideService,
                                     RatingService ratingService, SimulatedClock clock) throws Exception {
        for (int i = 0; i < world.getCustomers().size(); i++) {
            Customer c = world.getCustomers().get(i);
            System.out.println(i + ": " + c.getName() + " (" + c.getLocation().getName()
                    + ", Wallet: " + c.getWalletBalance() + ", Fees: " + c.getOutstandingFees() + ")");
        }
        System.out.print("Pick customer index: ");
        Customer customer = world.getCustomer(Integer.parseInt(sc.nextLine().trim()));

        System.out.println("1. Fare Estimates  2. Book Ride  3. Reveal OTP  4. Cancel Active Ride  5. Top Up Wallet  6. Rate Captain");
        String act = sc.nextLine().trim();
        switch (act) {
            case "1" -> {
                Location drop = pickPlace(sc, "Select destination");
                for (FareEstimate e : rideService.estimateAll(customer.getLocation(), drop, clock.now())) {
                    System.out.println(e);
                }
            }
            case "2" -> {
                Location drop = pickPlace(sc, "Select destination");
                System.out.print("Vehicle (BIKE, AUTO, CAB_ECONOMY, CAB_PREMIUM): ");
                VehicleType vt = VehicleType.valueOf(sc.nextLine().trim().toUpperCase());
                System.out.print("Payment (CASH, WALLET, UPI): ");
                PaymentMethod pm = PaymentMethod.valueOf(sc.nextLine().trim().toUpperCase());
                System.out.print("Coupon (blank for none): ");
                String coupon = sc.nextLine().trim();
                Ride r = rideService.bookRide(customer, customer.getLocation(), drop, vt, 1, pm,
                        coupon.isEmpty() ? null : coupon, clock.now());
                System.out.println("Booked " + r.getId() + " with Captain " + r.getCaptain().getName());
            }
            case "3" -> {
                Ride r = findLatestRide(rideService, customer);
                System.out.println(r == null ? "No ride found." : "OTP: " + r.revealOtpTo(customer));
            }
            case "4" -> {
                Ride r = findLatestRide(rideService, customer);
                if (r != null) {
                    System.out.println("Cancelled. Fee: " + rideService.cancelByCustomer(r, clock.now()));
                }
            }
            case "5" -> {
                System.out.print("Top-up amount: ");
                customer.topUpWallet(Money.of(sc.nextLine().trim()));
                System.out.println("New balance: " + customer.getWalletBalance());
            }
            case "6" -> {
                Ride r = findLatestRide(rideService, customer);
                if (r != null) {
                    System.out.print("Stars (1-5): ");
                    ratingService.rateCaptain(r, customer, Integer.parseInt(sc.nextLine().trim()));
                }
            }
            default -> System.out.println("Unknown action.");
        }
    }

    private static void captainMenu(Scanner sc, ChennaiWorld world, RideService rideService,
                                    RatingService ratingService, SimulatedClock clock) throws Exception {
        for (int i = 0; i < world.getCaptains().size(); i++) {
            Captain c = world.getCaptains().get(i);
            System.out.println(i + ": " + c.getName() + " [" + c.getStatus() + ", "
                    + c.getVehicle().getType() + ", Dues: " + c.getDuesOwed() + "]");
        }
        System.out.print("Pick captain index: ");
        Captain cap = world.getCaptain(Integer.parseInt(sc.nextLine().trim()));
        System.out.println("1. Verify KYC & Go Online  2. Go Offline  3. Mark Arrived  4. Start Ride (OTP)  5. Reach Drop & Collect  6. Settle Dues  7. Cancel Assigned Ride");
        String act = sc.nextLine().trim();
        switch (act) {
            case "1" -> {
                if (cap.getStatus() == CaptainStatus.KYC_PENDING) cap.verifyKyc();
                cap.goOnline(cap.getLocation(), clock.now());
                System.out.println(cap.getName() + " is now AVAILABLE.");
            }
            case "2" -> cap.goOffline();
            case "3" -> {
                Ride r = rideService.findRideById(cap.getCurrentRideId());
                if (r != null) {
                    if (clock.now().isBefore(r.getEta())) clock.advanceTo(r.getEta());
                    rideService.markCaptainArrived(r, clock.now());
                }
            }
            case "4" -> {
                Ride r = rideService.findRideById(cap.getCurrentRideId());
                if (r != null) {
                    System.out.print("Enter OTP: ");
                    rideService.startRide(r, sc.nextLine().trim(), clock.now());
                }
            }
            case "5" -> {
                Ride r = rideService.findRideById(cap.getCurrentRideId());
                if (r != null) {
                    if (clock.now().isBefore(r.getExpectedDropTime())) clock.advanceTo(r.getExpectedDropTime());
                    rideService.reachDestination(r, clock.now());
                    Payable pay = switch (r.getRequest().getPaymentMethod()) {
                        case WALLET -> new WalletPayment(r.getRequest().getCustomer());
                        case UPI -> new UpiPayment(false);
                        case CASH -> new CashPayment();
                    };
                    rideService.payForRide(r, pay, clock.now());
                }
            }
            case "6" -> {
                cap.settleDues();
                System.out.println("Dues settled: " + cap.getDuesOwed());
            }
            case "7" -> {
                Ride r = rideService.findRideById(cap.getCurrentRideId());
                if (r != null) {
                    Captain next = rideService.cancelByCaptainAndReassign(r, clock.now());
                    System.out.println("Reassigned to " + next.getName());
                }
            }
            default -> System.out.println("Unknown action.");
        }
    }

    private static void opsMenu(ChennaiWorld world, RideService rideService,
                                EarningsService earningsService, RatingService ratingService,
                                NotificationLog notificationLog) {
        System.out.println("\n--- All Rides (" + rideService.getTotalRides() + ") ---");
        for (Ride r : rideService.getAllRides()) {
            System.out.println(r);
        }
        earningsService.printReport();
        ratingService.printLeaderboard(world.getCaptains());
        ratingService.printFlaggedCaptains(world.getCaptains());
        notificationLog.printAll();
    }

    private static void clockMenu(Scanner sc, SimulatedClock clock) {
        System.out.print("Advance minutes by: ");
        long mins = Long.parseLong(sc.nextLine().trim());
        System.out.println("Clock is now: " + clock.advanceMinutes(mins));
    }

    private static Location pickPlace(Scanner sc, String prompt) {
        Location[] places = {
                ChennaiPlaces.EGMORE, ChennaiPlaces.T_NAGAR, ChennaiPlaces.CHENNAI_CENTRAL,
                ChennaiPlaces.KOYAMBEDU, ChennaiPlaces.CHENNAI_AIRPORT, ChennaiPlaces.TAMBARAM,
                ChennaiPlaces.CHROMEPET, ChennaiPlaces.PERUNGUDI, ChennaiPlaces.SHOLINGANALLUR
        };
        System.out.println(prompt + ":");
        for (int i = 0; i < places.length; i++) {
            System.out.println(i + ": " + places[i].getName());
        }
        return places[Integer.parseInt(sc.nextLine().trim())];
    }

    private static Ride findLatestRide(RideService rideService, Customer customer) {
        List<Ride> list = rideService.getCustomerRides(customer);
        return list.isEmpty() ? null : list.get(list.size() - 1);
    }
}
