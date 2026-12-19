package com.scholarmate.dto;

import com.scholarmate.entity.Notification;
import com.scholarmate.entity.NotificationType;

import java.time.Instant;

public record NotificationResponse(Long id, NotificationType type, String title, String body, String link,
                                   Instant createdAt, boolean read) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLink(),
                n.getCreatedAt(), n.getReadAt() != null);
    }
}
