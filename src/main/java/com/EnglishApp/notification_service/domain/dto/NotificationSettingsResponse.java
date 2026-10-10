package com.EnglishApp.notification_service.domain.dto;

import java.time.LocalTime;

public record NotificationSettingsResponse(
        boolean enabled,
        boolean reviewReminderEnabled,
        LocalTime reviewReminderTime,
        boolean streakReminderEnabled,
        LocalTime streakReminderTime,
        boolean questEnabled,
        boolean achievementEnabled,
        boolean groupActivityEnabled,
        boolean socialEnabled,
        boolean systemEnabled
) {
    public static NotificationSettingsResponse defaults() {
        return new NotificationSettingsResponse(
                true,
                true,
                LocalTime.of(19, 0),
                true,
                LocalTime.of(20, 0),
                true,
                true,
                true,
                true,
                true
        );
    }
}
