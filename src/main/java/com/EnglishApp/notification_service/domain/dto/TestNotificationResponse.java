package com.EnglishApp.notification_service.domain.dto;

public record TestNotificationResponse(
        Long notificationId,
        int sentCount,
        int failedCount
) {
}
