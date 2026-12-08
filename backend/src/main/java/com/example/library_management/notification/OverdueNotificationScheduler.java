package com.example.library_management.notification;

import com.example.library_management.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.overdue.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class OverdueNotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(OverdueNotificationScheduler.class);

    private final NotificationService notificationService;

    public OverdueNotificationScheduler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "${app.overdue.notification-cron:0 0 1 * * *}", zone = "UTC")
    public void runDailyOverdueCheck() {
        int dispatched = notificationService.generateOverdueNotifications();
        if (dispatched > 0) {
            log.info("Dispatched {} overdue loan notification(s)", dispatched);
        }
    }
}
