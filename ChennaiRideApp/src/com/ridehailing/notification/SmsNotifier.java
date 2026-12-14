
package com.ridehailing.notification;

import com.ridehailing.model.user.User;
import java.util.EnumSet;
import java.util.Set;

public class SmsNotifier implements Notifier {

    private static final Set<RideEvent> IMPORTANT_EVENTS =
        EnumSet.of(
            RideEvent.CAPTAIN_ASSIGNED,
            RideEvent.RIDE_COMPLETED,
            RideEvent.PAYMENT_SUCCESS,
            RideEvent.PAYMENT_FAILED,
            RideEvent.RIDE_CANCELLED
        );

    @Override
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event)) {
            System.out.println(
                "[SMS] " + recipient.getName() + " | " + event
                + " | " + message
            );
        }
    }

    @Override
    public boolean handles(RideEvent event) {
        return IMPORTANT_EVENTS.contains(event);
    }
}
