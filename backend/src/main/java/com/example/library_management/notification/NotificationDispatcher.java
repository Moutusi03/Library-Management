package com.example.library_management.notification;

import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Dispatches notifications polymorphically to all configured {@link NotificationSender} implementations.
 */
@Service
public class NotificationDispatcher {

    private final List<NotificationSender> senders;

    public NotificationDispatcher(List<NotificationSender> senders) {
        this.senders = senders;
    }

    public void dispatchAll(NotificationMessage message) {
        for (NotificationSender sender : senders) {
            sender.send(message);
        }
    }
}
