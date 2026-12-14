
package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;

public final class FareReceipt {

    private final Money fareBeforeSurge;
    private final Money waitingCharge;
    private final Money surgeCharge;
    private final Money nightCharge;
    private final Money tripFare;
    private final Money couponDiscount;
    private final Money previousFees;
    private final Money subtotal;
    private final Money gst;
    private final Money total;

    public FareReceipt(
            Money fareBeforeSurge,
            Money waitingCharge,
            Money surgeCharge,
            Money nightCharge,
            Money minimumFare,
            String couponCode,
            Money previousFees) {

        this.fareBeforeSurge = fareBeforeSurge;
        this.waitingCharge = waitingCharge;
        this.surgeCharge = surgeCharge;
        this.nightCharge = nightCharge;
        this.previousFees = previousFees;

        this.tripFare = fareBeforeSurge
                .plus(waitingCharge)
                .plus(surgeCharge)
                .plus(nightCharge);

        Money discount = Money.of(0);

        boolean couponEligible =
                "FIRSTRIDE".equalsIgnoreCase(couponCode)
                && !tripFare.isLessThan(Money.of(100));

        if (couponEligible && tripFare.isGreaterThan(minimumFare)) {
            Money maximumDiscount = tripFare.minus(minimumFare);
            discount = Money.of(50).min(maximumDiscount);
        }

        this.couponDiscount = discount;

        this.subtotal = tripFare
                .minus(couponDiscount)
                .plus(previousFees);

        this.gst = subtotal.percent(5);

        this.total = subtotal.plus(gst);
    }

    public Money getFareBeforeSurge() {
        return fareBeforeSurge;
    }

    public Money getWaitingCharge() {
        return waitingCharge;
    }

    public Money getSurgeCharge() {
        return surgeCharge;
    }

    public Money getNightCharge() {
        return nightCharge;
    }

    public Money getTripFare() {
        return tripFare;
    }

    public Money getCouponDiscount() {
        return couponDiscount;
    }

    public Money getPreviousFees() {
        return previousFees;
    }

    public Money getSubtotal() {
        return subtotal;
    }

    public Money getGst() {
        return gst;
    }

    public Money getTotal() {
        return total;
    }

    @Override
    public String toString() {
        return """
                -------- CHENNAI RIDE RECEIPT --------
                Fare before surge : %s
                Waiting charge    : %s
                Surge charge      : %s
                Night charge      : %s
                Trip fare         : %s
                Coupon discount   : %s
                Previous fees     : %s
                Subtotal          : %s
                GST (5%%)          : %s
                --------------------------------------
                TOTAL             : %s
                --------------------------------------
                """.formatted(
                fareBeforeSurge,
                waitingCharge,
                surgeCharge,
                nightCharge,
                tripFare,
                couponDiscount,
                previousFees,
                subtotal,
                gst,
                total
        );
    }
}
