package com.scholarmate.controller;

import com.scholarmate.dto.NotificationResponse;
import com.scholarmate.dto.NotificationSettings;
import com.scholarmate.notifications.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** The signed-in user's notifications and email settings. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    /** The latest 50, newest first. */
    @GetMapping
    public List<NotificationResponse> list(Authentication auth) {
        return notifications.listForEmail(auth.getName());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(Authentication auth) {
        return Map.of("unread", notifications.unreadCountForEmail(auth.getName()));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id, Authentication auth) {
        return notifications.markReadForEmail(id, auth.getName());
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(Authentication auth) {
        notifications.markAllReadForEmail(auth.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/settings")
    public NotificationSettings settings(Authentication auth) {
        return notifications.settingsForEmail(auth.getName());
    }

    @PutMapping("/settings")
    public NotificationSettings updateSettings(@RequestBody NotificationSettings request, Authentication auth) {
        return notifications.updateSettingsForEmail(request, auth.getName());
    }
}
