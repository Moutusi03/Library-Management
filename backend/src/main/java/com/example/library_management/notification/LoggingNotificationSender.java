package com.example.library_management.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationSender.class);

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.OPERATIONAL_LOG;
    }

    @Override
    public void send(NotificationMessage message) {
        log.info(
                "Notification dispatched [type={}, recipientId={}, title={}]",
                message.type(),
                message.recipient() != null ? message.recipient().getId() : null,
                message.title()
        );
    }
}
