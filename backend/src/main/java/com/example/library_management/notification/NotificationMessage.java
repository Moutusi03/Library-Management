package com.example.library_management.notification;

import com.example.library_management.domain.Profile;

public record NotificationMessage(
        Profile recipient,
        String type,
        String title,
        String message,
        String referenceType,
        Long referenceId
) {
}
