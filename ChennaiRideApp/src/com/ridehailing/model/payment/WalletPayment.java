
package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;
import com.ridehailing.exception.InsufficientWalletBalanceException;

public class WalletPayment implements Payable {

    private final Customer customer;
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "Payment not attempted";

    public WalletPayment(Customer customer) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }
        this.customer = customer;
    }

    @Override
    public PaymentStatus pay(Money amount)
            throws InsufficientWalletBalanceException {

        if (status != PaymentStatus.NOT_ATTEMPTED) {
            throw new IllegalStateException("Payment already attempted");
        }

        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }

        try {
            customer.debitWallet(amount);
            status = PaymentStatus.SUCCESS;
            message = "Wallet payment successful: " + amount;
        } catch (InsufficientWalletBalanceException e) {
            status = PaymentStatus.FAILED;
            message = "Wallet payment failed: Insufficient balance";
            throw e;
        }

        return status;
    }

    @Override
    public PaymentMethod method() {
        return PaymentMethod.WALLET;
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
