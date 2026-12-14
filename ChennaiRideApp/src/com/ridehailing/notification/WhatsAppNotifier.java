package com.ridehailing.notification;

import com.ridehailing.model.user.User;
import java.util.EnumSet;
import java.util.Set;

/**
 * Bonus Open/Closed Principle demonstration: added without changing a single line of RideService.
 */
public class WhatsAppNotifier implements Notifier {

    private static final Set<RideEvent> WHATSAPP_EVENTS =
            EnumSet.of(
                    RideEvent.CAPTAIN_ASSIGNED,
                    RideEvent.CAPTAIN_ARRIVED,
                    RideEvent.RIDE_COMPLETED,
                    RideEvent.PAYMENT_SUCCESS,
                    RideEvent.PAYMENT_FAILED,
                    RideEvent.RIDE_CANCELLED
            );

    @Override
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event)) {
            System.out.println(
                    "[WHATSAPP] " + recipient.getPhone() + " (" + recipient.getName() + ") | "
                            + event + " | " + message
            );
        }
    }

    @Override
    public boolean handles(RideEvent event) {
        return WHATSAPP_EVENTS.contains(event);
    }
}
