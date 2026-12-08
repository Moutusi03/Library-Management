package com.example.library_management.controller;

import com.example.library_management.dto.notification.NotificationCountResponse;
import com.example.library_management.dto.notification.NotificationResponse;
import com.example.library_management.dto.notification.UnreadCountResponse;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public Page<NotificationResponse> listMyNotifications(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return notificationService.listMyNotifications(caller.id(), unreadOnly, pageable);
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public UnreadCountResponse getUnreadCount(@AuthenticationPrincipal AuthenticatedUser caller) {
        return new UnreadCountResponse(notificationService.getUnreadCount(caller.id()));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public NotificationResponse markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return notificationService.markAsRead(caller.id(), id);
    }

    @PatchMapping("/read-all")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public NotificationCountResponse markAllAsRead(@AuthenticationPrincipal AuthenticatedUser caller) {
        return new NotificationCountResponse(notificationService.markAllAsRead(caller.id()));
    }

    @PostMapping("/overdue/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public NotificationCountResponse dispatchOverdueNotifications() {
        return new NotificationCountResponse(notificationService.generateOverdueNotifications());
    }
}
