package com.ridehailing.model.user;

import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.OutstandingFee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class Customer extends User {

    private static int nextId = 1001;

    private final String upiId;
    private Money walletBalance;
    private final List<OutstandingFee> outstandingFeeItems;

    private final List<String> rideHistory;
    private final Set<String> usedCoupons;

    public Customer(String name, String phone,
                    Location location, String upiId) {

        super("CUS-" + nextId++, name, phone, location);

        if (upiId == null || !upiId.contains("@")) {
            throw new IllegalArgumentException("Invalid UPI ID");
        }

        this.upiId = upiId;
        this.walletBalance = Money.ZERO;
        this.outstandingFeeItems = new ArrayList<>();

        this.rideHistory = new ArrayList<>();
        this.usedCoupons = new HashSet<>();
    }

    @Override
    public String getRole() {
        return "Customer";
    }

    public String getUpiId() {
        return upiId;
    }

    public Money getWalletBalance() {
        return walletBalance;
    }

    public Money getOutstandingFees() {
        Money total = Money.ZERO;
        for (OutstandingFee fee : outstandingFeeItems) {
            total = total.plus(fee.getAmount());
        }
        return total;
    }

    public List<OutstandingFee> getOutstandingFeeItems() {
        return Collections.unmodifiableList(outstandingFeeItems);
    }

    public void topUpWallet(Money amount) {
        if (amount == null || amount.isZero()
                || amount.isGreaterThan(Money.of(10000))) {
            throw new IllegalArgumentException(
                    "Top-up must be positive and at most ₹10,000"
            );
        }

        walletBalance = walletBalance.plus(amount);
    }

    public void debitWallet(Money amount)
            throws InsufficientWalletBalanceException {
        if (amount == null || amount.isZero()) {
            throw new IllegalArgumentException(
                    "Debit amount must be positive"
            );
        }

        if (walletBalance.isLessThan(amount)) {
            throw new InsufficientWalletBalanceException(
                    walletBalance, amount
            );
        }

        walletBalance = walletBalance.minus(amount);
    }

    public void completeTripAt(Location drop) {
        moveTo(Objects.requireNonNull(drop, "Drop location cannot be null"));
    }

    public List<String> getRideHistory() {
        return Collections.unmodifiableList(rideHistory);
    }

    public void addRideToHistory(String rideId) {
        if (rideId == null || rideId.isBlank()) {
            throw new IllegalArgumentException("Invalid ride ID");
        }

        rideHistory.add(rideId);
    }

    public void addOutstandingFee(OutstandingFee fee) {
        Objects.requireNonNull(fee, "Outstanding fee cannot be null");
        outstandingFeeItems.add(fee);
    }

    public List<OutstandingFee> clearOutstandingFees() {
        List<OutstandingFee> cleared = new ArrayList<>(outstandingFeeItems);
        outstandingFeeItems.clear();
        return Collections.unmodifiableList(cleared);
    }

    public boolean hasUsedCoupon(String coupon) {
        if (coupon == null) return false;
        return usedCoupons.contains(coupon.toUpperCase());
    }

    public boolean useCoupon(String coupon) {
        if (coupon == null || coupon.isBlank()) {
            throw new IllegalArgumentException("Invalid coupon");
        }

        return usedCoupons.add(coupon.toUpperCase());
    }
}
