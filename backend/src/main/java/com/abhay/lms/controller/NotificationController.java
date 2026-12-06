package com.abhay.lms.controller;

import com.abhay.lms.response.ApiResponse;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse> listNotifications(Authentication auth) {
        AuthenticatedUserPrincipal user = (AuthenticatedUserPrincipal) auth.getPrincipal();
        return ResponseEntity.ok(new ApiResponse("Notifications retrieved", Map.of(
                "notifications", notificationService.getUserNotifications(user.id()),
                "unreadCount", notificationService.getUnreadCount(user.id())
        )));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse> markRead(@PathVariable Long id, Authentication auth) {
        AuthenticatedUserPrincipal user = (AuthenticatedUserPrincipal) auth.getPrincipal();
        return ResponseEntity.ok(new ApiResponse("Notification marked read", notificationService.markRead(id, user.id())));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse> markAllRead(Authentication auth) {
        AuthenticatedUserPrincipal user = (AuthenticatedUserPrincipal) auth.getPrincipal();
        notificationService.markAllRead(user.id());
        return ResponseEntity.ok(new ApiResponse("All notifications marked read", null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteNotification(@PathVariable Long id, Authentication auth) {
        AuthenticatedUserPrincipal user = (AuthenticatedUserPrincipal) auth.getPrincipal();
        notificationService.deleteNotification(id, user.id());
        return ResponseEntity.ok(new ApiResponse("Notification deleted", null));
    }
}
