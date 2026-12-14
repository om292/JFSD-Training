package com.ridehailing.service;

import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class EarningsService {

    public static final int COMMISSION_PERCENT = 20;

    private final Map<String, DayEarnings> dailyRecords =
            new LinkedHashMap<>();

    private Money totalPaidByCustomers = Money.ZERO;
    private Money totalCaptainEarnings = Money.ZERO;
    private Money totalCommission = Money.ZERO;
    private Money totalGst = Money.ZERO;
    private Money totalCashCollected = Money.ZERO;
    private Money totalDigitalCollected = Money.ZERO;

    private final Set<String> processedRides = new HashSet<>();

    // Per-captain, per-day earnings record.
    public static class DayEarnings {

        private final String captainId;
        private final LocalDate date;

        private Money earnings = Money.ZERO;
        private Money commission = Money.ZERO;
        private Money gst = Money.ZERO;
        private Money cashCollected = Money.ZERO;
        private Money digitalCollected = Money.ZERO;
        private Money totalCollected = Money.ZERO;

        private DayEarnings(String captainId, LocalDate date) {
            this.captainId = captainId;
            this.date = date;
        }

        public String getCaptainId() {
            return captainId;
        }

        public LocalDate getDate() {
            return date;
        }

        public Money getEarnings() {
            return earnings;
        }

        public Money getCommission() {
            return commission;
        }

        public Money getGst() {
            return gst;
        }

        public Money getCashCollected() {
            return cashCollected;
        }

        public Money getDigitalCollected() {
            return digitalCollected;
        }

        public Money getTotalCollected() {
            return totalCollected;
        }

        @Override
        public String toString() {
            return "DayEarnings{" +
                    "captainId='" + captainId + '\'' +
                    ", date=" + date +
                    ", earnings=" + earnings +
                    ", commission=" + commission +
                    ", gst=" + gst +
                    ", cash=" + cashCollected +
                    ", digital=" + digitalCollected +
                    '}';
        }
    }

    public void recordPayment(Ride ride,
                              Payable payment,
                              LocalDateTime at)
            throws InvalidRideStatusException {
        recordPayment(ride, payment, List.of(), at);
    }

    // Record a successfully paid ride and credit any settled prior cancellation/no-show fees
    // to the captains who lost their time.
    public void recordPayment(Ride ride,
                              Payable payment,
                              List<OutstandingFee> settledFees,
                              LocalDateTime at)
            throws InvalidRideStatusException {

        if (ride == null || payment == null || settledFees == null || at == null) {
            throw new IllegalArgumentException("Invalid earnings details");
        }

        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new InvalidRideStatusException("Only completed rides can be recorded");
        }

        if (payment.status() != PaymentStatus.SUCCESS) {
            throw new IllegalArgumentException("Payment must be successful");
        }

        if (processedRides.contains(ride.getId())) {
            throw new IllegalStateException("Ride earnings already recorded");
        }

        Captain captain = ride.getCaptain();
        FareReceipt receipt = ride.getReceipt();

        if (captain == null || receipt == null) {
            throw new IllegalStateException("Captain or fare receipt is missing");
        }

        Money total = receipt.getTotal();
        Money gst = receipt.getGst();

        // Ride net (excluding previous cancellation/no-show fees)
        Money rideNet = receipt.getTripFare().minus(receipt.getCouponDiscount());
        Money rideCommission = rideNet.percent(COMMISSION_PERCENT);
        Money rideCaptainEarnings = rideNet.minus(rideCommission);

        DayEarnings rideDay = getOrCreateRecord(captain.getId(), at.toLocalDate());
        rideDay.earnings = rideDay.earnings.plus(rideCaptainEarnings);
        rideDay.commission = rideDay.commission.plus(rideCommission);
        rideDay.gst = rideDay.gst.plus(gst);
        rideDay.totalCollected = rideDay.totalCollected.plus(total);

        Money totalRideAndFeeCaptainEarnings = rideCaptainEarnings;
        Money totalRideAndFeeCommission = rideCommission;

        // Credit each previous fee (minus 20% commission) to the captain who lost their time
        for (OutstandingFee fee : settledFees) {
            Money feeCommission = fee.getAmount().percent(COMMISSION_PERCENT);
            Money feeCaptainEarnings = fee.getAmount().minus(feeCommission);

            DayEarnings feeDay = getOrCreateRecord(fee.getCaptain().getId(), at.toLocalDate());
            feeDay.earnings = feeDay.earnings.plus(feeCaptainEarnings);
            feeDay.commission = feeDay.commission.plus(feeCommission);

            totalRideAndFeeCaptainEarnings = totalRideAndFeeCaptainEarnings.plus(feeCaptainEarnings);
            totalRideAndFeeCommission = totalRideAndFeeCommission.plus(feeCommission);
        }

        totalPaidByCustomers = totalPaidByCustomers.plus(total);
        totalCaptainEarnings = totalCaptainEarnings.plus(totalRideAndFeeCaptainEarnings);
        totalCommission = totalCommission.plus(totalRideAndFeeCommission);
        totalGst = totalGst.plus(gst);

        if (payment.method() == PaymentMethod.CASH) {
            rideDay.cashCollected = rideDay.cashCollected.plus(total);
            totalCashCollected = totalCashCollected.plus(total);

            // Captain collected full cash (total) and keeps only rideCaptainEarnings.
            // Platform commission, GST, and fees belonging to other captains are owed as dues.
            Money dues = total.minus(rideCaptainEarnings);
            if (!dues.isZero()) {
                captain.addDues(dues);
            }
        } else {
            rideDay.digitalCollected = rideDay.digitalCollected.plus(total);
            totalDigitalCollected = totalDigitalCollected.plus(total);
        }

        processedRides.add(ride.getId());
    }

    private DayEarnings getOrCreateRecord(String captainId, LocalDate date) {
        String key = captainId + "_" + date;
        return dailyRecords.computeIfAbsent(key, k -> new DayEarnings(captainId, date));
    }

    public DayEarnings getDayEarnings(String captainId, LocalDate date) {
        return dailyRecords.get(captainId + "_" + date);
    }

    public List<DayEarnings> getAllDailyRecords() {
        return Collections.unmodifiableList(new ArrayList<>(dailyRecords.values()));
    }

    public Money getTotalPaidByCustomers() {
        return totalPaidByCustomers;
    }

    public Money getTotalCaptainEarnings() {
        return totalCaptainEarnings;
    }

    public Money getTotalCommission() {
        return totalCommission;
    }

    public Money getTotalGst() {
        return totalGst;
    }

    public Money getTotalCashCollected() {
        return totalCashCollected;
    }

    public Money getTotalDigitalCollected() {
        return totalDigitalCollected;
    }

    // Check both accounting equations.
    public boolean isBalanced() {
        Money distributed = totalCaptainEarnings
                .plus(totalCommission)
                .plus(totalGst);

        Money collected = totalCashCollected
                .plus(totalDigitalCollected);

        return totalPaidByCustomers.equals(distributed)
                && totalPaidByCustomers.equals(collected);
    }

    public void printReport() {
        System.out.println("\n========== EARNINGS REPORT ==========");

        for (DayEarnings day : dailyRecords.values()) {
            System.out.println(day);
        }

        System.out.println("-------------------------------------");
        System.out.println("Customer payments: " + totalPaidByCustomers);
        System.out.println("Captain earnings: " + totalCaptainEarnings);
        System.out.println("Platform commission: " + totalCommission);
        System.out.println("GST: " + totalGst);
        System.out.println("Cash collected: " + totalCashCollected);
        System.out.println("Digital collected: " + totalDigitalCollected);
        System.out.println("Books balanced: " + (isBalanced() ? "YES" : "NO"));
        System.out.println("=====================================");
    }
}
