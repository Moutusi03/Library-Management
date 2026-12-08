package com.example.library_management.notification;

/**
 * Abstraction for dispatching library notifications across delivery channels.
 */
public interface NotificationSender {

    NotificationChannel channel();

    void send(NotificationMessage message);
}
