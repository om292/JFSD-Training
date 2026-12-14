
package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.exception.RideHailingException;

public interface Payable {

    PaymentStatus pay(Money amount) throws RideHailingException;

    PaymentMethod method();

    PaymentStatus status();

    String resultMessage();
}
