
package com.ridehailing.notification;

import com.ridehailing.model.user.User;

public class PushNotifier implements Notifier {

    @Override
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event)) {
            System.out.println(
                "[PUSH] " + recipient.getName() + " | " + event
                + " | " + message
            );
        }
    }

    @Override
    public boolean handles(RideEvent event) {
        return true;
    }
}
