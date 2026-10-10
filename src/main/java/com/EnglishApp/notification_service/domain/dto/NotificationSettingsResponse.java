package com.EnglishApp.notification_service.domain.dto;

import java.util.List;

public record NotificationSettingsResponse(
        boolean pushEnabled,
        String timezone,
        List<NotificationTypeSettingResponse> notificationTypes
) {
}
