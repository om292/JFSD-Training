
package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import java.util.Random;

public class UpiPayment implements Payable {

    private static final Random RANDOM = new Random(42);

    private final boolean bankOutage;
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "Payment not attempted";

    public UpiPayment(boolean bankOutage) {
        this.bankOutage = bankOutage;
    }

    @Override
    public PaymentStatus pay(Money amount) {
        if (status != PaymentStatus.NOT_ATTEMPTED) {
            throw new IllegalStateException("Payment already attempted");
        }

        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }

        if (bankOutage) {
            status = PaymentStatus.FAILED;
            message = "UPI payment failed: Bank server is unavailable";
            return status;
        }

        long reference = 100000000000L
                + (Math.abs(RANDOM.nextLong()) % 900000000000L);

        status = PaymentStatus.SUCCESS;
        message = "UPI payment successful. Reference: " + reference;

        return status;
    }

    @Override
    public PaymentMethod method() {
        return PaymentMethod.UPI;
    }

    @Override
    public PaymentStatus status() {
        return status;
    }

    @Override
    public String resultMessage() {
        return message;
    }
}
