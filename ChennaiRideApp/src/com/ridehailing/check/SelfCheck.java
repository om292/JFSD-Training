package com.ridehailing.check;

import com.ridehailing.exception.*;
import com.ridehailing.model.common.ChennaiPlaces;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.CashPayment;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.payment.WalletPayment;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;

import java.time.LocalDateTime;
import java.util.List;

public class SelfCheck {

    private int passed = 0;
    private int failed = 0;

    private void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    public static void main(String[] args) {
        SelfCheck runner = new SelfCheck();
        runner.runAll();
        if (runner.failed > 0) {
            System.exit(1);
        }
    }

    public boolean runAll() {
        System.out.println("\n======================================");
        System.out.println("       CHENNAI RIDE SELF-CHECK");
        System.out.println("======================================");

        LocalDateTime t0 = LocalDateTime.of(2026, 12, 11, 10, 0);

        // 1. Money.of("10.005") -> ₹10.01
        check("1. Money rounding HALF_UP",
                Money.of("10.005").equals(Money.of("10.01")));

        // 2. Money.of(10).minus(Money.of(20)) -> IllegalArgumentException
        boolean threwNegMoney = false;
        try {
            Money.of(10).minus(Money.of(20));
        } catch (IllegalArgumentException e) {
            threwNegMoney = true;
        }
        check("2. Negative money throws IllegalArgumentException", threwNegMoney);

        // 3. Invalid TN plate -> IllegalArgumentException
        boolean threwPlate = false;
        try {
            new Bike("KA-01-AB-1234", "Splendor");
        } catch (IllegalArgumentException e) {
            threwPlate = true;
        }
        check("3. Non-TN plate throws IllegalArgumentException", threwPlate);

        // 4. Bike, 1 km, 3 min -> Minimum fare ₹25.00
        Bike bike = new Bike("TN-09-AB-0001", "Splendor");
        check("4. Bike minimum fare ₹25.00",
                bike.calculateBaseFare(1.0, 3).equals(Money.of("25.00")));

        // 5. Worked Example 1: Day ride, Cab Economy, 10 km, 25 min, no surge -> Total ₹238.88
        FareService fareService = new FareService();
        FareReceipt ex1 = fareService.generateReceipt(
                new CabEconomy("TN-09-EF-0002", "Dzire"),
                10.0, 25, 0, 1.0, false);
        check("5. Worked Example 1 Total ₹238.88",
                ex1.getSubtotal().equals(Money.of("227.50"))
                        && ex1.getGst().equals(Money.of("11.38"))
                        && ex1.getTotal().equals(Money.of("238.88")));

        // 6. Worked Example 2: Night Auto, 8 km, 20 min, surge 1.2, waited 6 min, FIRSTRIDE, ₹25 old fee -> Total ₹178.00
        FareReceipt ex2 = fareService.generateReceipt(
                new Auto("TN-09-CD-0003", "RE"),
                8.0, 20, 6, 1.2, true, "FIRSTRIDE", Money.of(25));
        check("6. Worked Example 2 Total ₹178.00",
                ex2.getTripFare().equals(Money.of("194.52"))
                        && ex2.getCouponDiscount().equals(Money.of("50.00"))
                        && ex2.getSubtotal().equals(Money.of("169.52"))
                        && ex2.getGst().equals(Money.of("8.48"))
                        && ex2.getTotal().equals(Money.of("178.00")));

        // 7. Surge: peak, hotspot, 4 open requests, 2 free captains -> 1.8
        check("7. Surge peak+hotspot+4open+2free = 1.8",
                Double.compare(fareService.calculateSurge(true, true, 4, 2), 1.8) == 0);

        // 8. Surge with 0 free captains at 3 PM -> 1.5
        check("8. Surge non-peak 0 free captains = 1.5",
                Double.compare(fareService.calculateSurge(false, false, 0, 0), 1.5) == 0);

        // 9. Booking with an active ride -> ActiveRideExistsException
        CaptainService capSvc = new CaptainService();
        CustomerService custSvc = new CustomerService();
        EarningsService earnSvc = new EarningsService();
        NotificationLog notifLog = new NotificationLog();
        List<Notifier> notifiers = List.of(new PushNotifier(), new SmsNotifier(), new WhatsAppNotifier());
        MatchingService matchSvc = new MatchingService();
        RideService rideSvc = new RideService(
                capSvc, matchSvc, fareService, new PaymentService(), earnSvc, notifiers, notifLog);

        Customer alice = new Customer("Alice", "+91 98401 11111", ChennaiPlaces.EGMORE, "alice@okhdfc");
        custSvc.registerCustomer(alice);
        Captain capCab = new Captain("Cap1", "+91 98401 22222", ChennaiPlaces.EGMORE,
                new CabEconomy("TN-09-XY-1111", "Swift"));
        capCab.verifyKyc();
        try {
            capCab.goOnline(ChennaiPlaces.EGMORE, t0);
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }
        capSvc.registerCaptain(capCab);

        Ride activeRide = null;
        boolean threwActiveRide = false;
        try {
            activeRide = rideSvc.bookRide(alice, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                    VehicleType.CAB_ECONOMY, 1, t0);
            rideSvc.bookRide(alice, ChennaiPlaces.EGMORE, ChennaiPlaces.CHENNAI_AIRPORT,
                    VehicleType.CAB_ECONOMY, 1, t0.plusMinutes(1));
        } catch (ActiveRideExistsException e) {
            threwActiveRide = true;
        } catch (RideHailingException e) {
            threwActiveRide = false;
        }
        check("9. Booking with active ride throws ActiveRideExistsException", threwActiveRide);

        // 10. 4 passengers on an Auto -> InvalidBookingException
        Customer bob = new Customer("Bob", "+91 98401 33333", ChennaiPlaces.T_NAGAR, "bob@okaxis");
        boolean threwPax = false;
        try {
            rideSvc.bookRide(bob, ChennaiPlaces.T_NAGAR, ChennaiPlaces.TAMBARAM,
                    VehicleType.AUTO, 4, t0);
        } catch (InvalidBookingException e) {
            threwPax = true;
        } catch (RideHailingException ignored) {
        }
        check("10. 4 passengers on Auto throws InvalidBookingException", threwPax);

        // 11. Calling start() while CAPTAIN_ASSIGNED -> InvalidRideStatusException
        boolean threwStartWhileAssigned = false;
        try {
            String otp = activeRide.revealOtpTo(alice);
            activeRide.start(otp, t0.plusMinutes(2), 10);
        } catch (InvalidRideStatusException e) {
            threwStartWhileAssigned = true;
        } catch (RideHailingException ignored) {
        }
        check("11. start() while CAPTAIN_ASSIGNED throws InvalidRideStatusException", threwStartWhileAssigned);

        // Arrive & verify Check 22 (wrong customer asking OTP) before starting
        try {
            rideSvc.markCaptainArrived(activeRide, activeRide.getEta().plusMinutes(1));
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }

        // 22. Another customer asks for the OTP -> IllegalArgumentException
        boolean threwWrongCustOtp = false;
        try {
            activeRide.revealOtpTo(bob);
        } catch (IllegalArgumentException e) {
            threwWrongCustOtp = true;
        }
        check("22. Another customer asking OTP throws IllegalArgumentException", threwWrongCustOtp);

        // Start ride properly to test Check 12 & Check 14
        LocalDateTime startedAt = activeRide.getArrivedAt().plusMinutes(1);
        try {
            rideSvc.startRide(activeRide, activeRide.revealOtpTo(alice), startedAt);
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }

        // 12. Cancelling an IN_PROGRESS ride -> InvalidRideStatusException
        boolean threwCancelInProgress = false;
        try {
            rideSvc.cancelByCustomer(activeRide, startedAt.plusMinutes(2));
        } catch (InvalidRideStatusException e) {
            threwCancelInProgress = true;
        }
        check("12. Cancelling IN_PROGRESS ride throws InvalidRideStatusException", threwCancelInProgress);

        // 14. Changing destination twice -> second call throws
        boolean threwSecondDest = false;
        try {
            rideSvc.changeDestination(activeRide, ChennaiPlaces.CHROMEPET, startedAt.plusMinutes(5));
            rideSvc.changeDestination(activeRide, ChennaiPlaces.PERUNGUDI, startedAt.plusMinutes(8));
        } catch (IllegalArgumentException e) {
            threwSecondDest = true;
        } catch (RideHailingException ignored) {
        }
        check("14. Changing destination twice throws on second call", threwSecondDest);

        // Finish activeRide so Alice & capCab are free again
        try {
            rideSvc.reachDestination(activeRide, activeRide.getExpectedDropTime());
            rideSvc.payForRide(activeRide, new CashPayment(), activeRide.getExpectedDropTime());
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }

        // 17. Paying a COMPLETED ride again -> InvalidRideStatusException
        boolean threwPayTwice = false;
        try {
            rideSvc.payForRide(activeRide, new CashPayment(), activeRide.getExpectedDropTime().plusMinutes(1));
        } catch (InvalidRideStatusException e) {
            threwPayTwice = true;
        } catch (RideHailingException ignored) {
        }
        check("17. Paying COMPLETED ride twice throws InvalidRideStatusException", threwPayTwice);

        // 13. Third wrong OTP -> CANCELLED with OTP_FAILED, fee ₹0
        LocalDateTime t1 = activeRide.getCompletedAt().plusMinutes(10);
        Customer charlie = new Customer("Charlie", "+91 98401 44444", ChennaiPlaces.CHROMEPET, "charlie@oksbi");
        Ride otpRide = null;
        try {
            otpRide = rideSvc.bookRide(charlie, ChennaiPlaces.CHROMEPET, ChennaiPlaces.TAMBARAM,
                    VehicleType.CAB_ECONOMY, 1, t1);
            rideSvc.markCaptainArrived(otpRide, otpRide.getEta());
            String realOtp = otpRide.revealOtpTo(charlie);
            String wrongOtp = realOtp.equals("0000") ? "9999" : "0000";
            for (int i = 0; i < 3; i++) {
                try {
                    rideSvc.startRide(otpRide, wrongOtp, otpRide.getArrivedAt().plusMinutes(1));
                } catch (InvalidOtpException ignored) {
                }
            }
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }
        check("13. Third wrong OTP auto-cancels with OTP_FAILED & ₹0 fee",
                otpRide.getStatus() == RideStatus.CANCELLED
                        && otpRide.getCancellationReason() == CancellationReason.OTP_FAILED
                        && otpRide.getCancellationFee().equals(Money.ZERO));

        // 20. Rating a cancelled ride -> InvalidRideStatusException
        RatingService ratingSvc = new RatingService();
        boolean threwRateCancelled = false;
        try {
            ratingSvc.rateCaptain(otpRide, charlie, 5);
        } catch (InvalidRideStatusException e) {
            threwRateCancelled = true;
        }
        check("20. Rating cancelled ride throws InvalidRideStatusException", threwRateCancelled);

        // 15. Customer cancels within 2 min -> Fee ₹0
        LocalDateTime t2 = t1.plusMinutes(20);
        Money cancelWithin2MinFee = Money.of(999);
        try {
            Ride quickCancelRide = rideSvc.bookRide(charlie, ChennaiPlaces.CHROMEPET, ChennaiPlaces.TAMBARAM,
                    VehicleType.CAB_ECONOMY, 1, t2);
            cancelWithin2MinFee = rideSvc.cancelByCustomer(quickCancelRide, t2.plusMinutes(1));
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }
        check("15. Customer cancels within 2 min has ₹0 fee",
                cancelWithin2MinFee.equals(Money.ZERO));

        // 16. Wallet ₹50, fare ₹238.88 -> InsufficientWalletBalanceException, balance still ₹50
        Customer dave = new Customer("Dave", "+91 98401 55555", ChennaiPlaces.EGMORE, "dave@okaxis");
        dave.topUpWallet(Money.of(50));
        boolean threwWallet = false;
        try {
            WalletPayment wp = new WalletPayment(dave);
            wp.pay(Money.of("238.88"));
        } catch (InsufficientWalletBalanceException e) {
            threwWallet = true;
        }
        check("16. Wallet ₹50 vs ₹238.88 throws & preserves ₹50 balance",
                threwWallet && dave.getWalletBalance().equals(Money.of(50)));

        // 18. Captain with ₹540 dues on a cash ride -> Not eligible
        Captain indebtedCap = new Captain("CAP-2050", "Indebted", "+91 98401 66666",
                ChennaiPlaces.EGMORE, new Auto("TN-09-CD-5555", "RE"),
                50.0, List.of(), Money.of(540));
        indebtedCap.verifyKyc();
        try {
            indebtedCap.goOnline(ChennaiPlaces.EGMORE, t2);
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }
        RideRequest cashReq = new RideRequest(dave, ChennaiPlaces.EGMORE, ChennaiPlaces.T_NAGAR,
                VehicleType.AUTO, 1, PaymentMethod.CASH, null, t2);
        Ride dummyCashRide = new Ride(cashReq, 1.0,
                new FareEstimate(Money.of(50), 1.0, Money.of(50), 10, 4.0));
        String ineligReason = matchSvc.ineligibilityReason(indebtedCap, dummyCashRide, t2);
        check("18. Captain with ₹540 dues ineligible for cash ride",
                ineligReason != null && ineligReason.contains("blocked"));

        // 19. Captain on a ride calls goOffline() -> CaptainBusyException
        boolean threwCapBusy = false;
        try {
            indebtedCap.acceptRide("RIDE-TEST", t2);
            indebtedCap.goOffline();
        } catch (CaptainBusyException e) {
            threwCapBusy = true;
        }
        check("19. Captain on ride goOffline() throws CaptainBusyException", threwCapBusy);

        // 21. SmsNotifier.handles(RIDE_STARTED) -> false
        SmsNotifier sms = new SmsNotifier();
        check("21. SmsNotifier.handles(RIDE_STARTED) is false",
                !sms.handles(RideEvent.RIDE_STARTED));

        // 23. getRideHistory().add(...) -> UnsupportedOperationException
        boolean threwUnmod = false;
        try {
            alice.getRideHistory().add("FAKE-RIDE");
        } catch (UnsupportedOperationException e) {
            threwUnmod = true;
        }
        check("23. getRideHistory() is unmodifiable", threwUnmod);

        // 24. Two Money.of(20) objects -> equals is true
        check("24. Money.of(20).equals(Money.of(\"20.00\")) is true",
                Money.of(20).equals(Money.of("20.00")));

        // 25. Worked Example 3 split & EarningsService.isBalanced() is true
        EarningsService splitCheck = new EarningsService();
        Captain noShowCap = new Captain("NoShow", "+91 98401 77777", ChennaiPlaces.EGMORE,
                new Auto("TN-09-CD-7777", "RE"));
        Captain tripCap = new Captain("TripCap", "+91 98401 88888", ChennaiPlaces.EGMORE,
                new Auto("TN-09-CD-8888", "RE"));
        Ride ex3Ride = new Ride(
                new RideRequest(dave, ChennaiPlaces.EGMORE, ChennaiPlaces.T_NAGAR,
                        VehicleType.AUTO, 1, PaymentMethod.CASH, "FIRSTRIDE", t2),
                1.2, new FareEstimate(Money.of(133), 1.2, Money.of(160), 20, 8.0));
        try {
            tripCap.verifyKyc();
            tripCap.goOnline(ChennaiPlaces.EGMORE, t2);
            tripCap.acceptRide(ex3Ride.getId(), t2);
            ex3Ride.assignCaptain(tripCap, t2, t2.plusMinutes(2));
            tripCap.reachPickup(ChennaiPlaces.EGMORE);
            ex3Ride.markArrived(t2.plusMinutes(2));
            ex3Ride.start(ex3Ride.revealOtpTo(dave), t2.plusMinutes(8), 20);
            ex3Ride.reachDestination(t2.plusMinutes(28));
            ex3Ride.attachReceipt(ex2);
            CashPayment cashPay = new CashPayment();
            cashPay.pay(ex2.getTotal());
            ex3Ride.complete(cashPay, t2.plusMinutes(28));
            List<OutstandingFee> fees = List.of(
                    new OutstandingFee("RIDE-0001", noShowCap, Money.of(25), "No-show fee", t2.minusHours(1))
            );
            splitCheck.recordPayment(ex3Ride, cashPay, fees, t2.plusMinutes(28));
        } catch (RideHailingException e) {
            throw new AssertionError(e);
        }
        EarningsService.DayEarnings tripCapDay = splitCheck.getDayEarnings(tripCap.getId(), t2.toLocalDate());
        EarningsService.DayEarnings noShowCapDay = splitCheck.getDayEarnings(noShowCap.getId(), t2.toLocalDate());
        check("25. Worked Example 3 split & EarningsService.isBalanced()",
                splitCheck.isBalanced()
                        && tripCapDay.getEarnings().equals(Money.of("115.62"))
                        && noShowCapDay.getEarnings().equals(Money.of("20.00"))
                        && splitCheck.getTotalCommission().equals(Money.of("33.90"))
                        && splitCheck.getTotalGst().equals(Money.of("8.48"))
                        && tripCap.getDuesOwed().equals(Money.of("62.38")));

        // Extra check 26: Entity equality by id for Ride and User
        check("26. Ride and User equality + WhatsAppNotifier handles RIDE_COMPLETED",
                activeRide.equals(activeRide)
                        && alice.equals(custSvc.findById(alice.getId()))
                        && new WhatsAppNotifier().handles(RideEvent.RIDE_COMPLETED)
                        && !new WhatsAppNotifier().handles(RideEvent.RIDE_STARTED));

        System.out.println("--------------------------------------");
        System.out.printf("SelfCheck Result: %d/%d passed (%d failed)%n",
                passed, passed + failed, failed);
        System.out.println("======================================");
        return failed == 0;
    }
}
