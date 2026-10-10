package com.EnglishApp.notification_service.domain.dto;

import java.time.LocalTime;
import java.util.List;

public record NotificationTypeSettingResponse(
        String code,
        String name,
        String description,
        String groupCode,
        String groupName,
        boolean configurable,
        boolean enabled,
        List<LocalTime> reminderTimes
) {
}
