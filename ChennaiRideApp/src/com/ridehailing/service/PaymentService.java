
package com.ridehailing.service;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.exception.RideHailingException;

public class PaymentService {

    public PaymentStatus processPayment(Payable payment, Money amount)
            throws RideHailingException {

        if (payment == null || amount == null) {
            throw new IllegalArgumentException(
                    "Payment and amount cannot be null");
        }

        PaymentStatus result = payment.pay(amount);

        System.out.println("Payment Method: " + payment.method());
        System.out.println("Payment Status: " + result);
        System.out.println("Message: " + payment.resultMessage());

        return result;
    }

    public PaymentStatus retryPayment(Payable newPayment, Money amount)
            throws RideHailingException {

        System.out.println("\nRetrying payment...");

        // A retry must use a NEW payment object.
        return processPayment(newPayment, amount);
    }
}
