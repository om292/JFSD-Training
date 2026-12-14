
package com.ridehailing.notification;

import com.ridehailing.model.user.User;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotificationLog {

    private final List<String> messages = new ArrayList<>();

    public void add(User recipient, RideEvent event, String message) {
        if (recipient == null || event == null || message == null) {
            throw new IllegalArgumentException(
                "Notification details cannot be null"
            );
        }

        messages.add(
            recipient.getName() + " | " + event + " | " + message
        );
    }

    public List<String> getAllMessages() {
        return Collections.unmodifiableList(messages);
    }

    public List<String> getMessagesFor(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        List<String> result = new ArrayList<>();
        String prefix = user.getName() + " | ";

        for (String message : messages) {
            if (message.startsWith(prefix)) {
                result.add(message);
            }
        }

        return Collections.unmodifiableList(result);
    }

    public void printAll() {
        System.out.println("\n===== NOTIFICATION LOG =====");

        for (String message : messages) {
            System.out.println(message);
        }
    }
}
