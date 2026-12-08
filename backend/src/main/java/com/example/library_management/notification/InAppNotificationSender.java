package com.example.library_management.notification;

import com.example.library_management.domain.Notification;
import com.example.library_management.repository.NotificationRepository;
import org.springframework.stereotype.Component;

@Component
public class InAppNotificationSender implements NotificationSender {

    private final NotificationRepository notificationRepository;

    public InAppNotificationSender(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public void send(NotificationMessage message) {
        Notification notification = new Notification(
                message.recipient(),
                message.type(),
                message.title(),
                message.message(),
                message.referenceType(),
                message.referenceId()
        );
        notificationRepository.save(notification);
    }
}
