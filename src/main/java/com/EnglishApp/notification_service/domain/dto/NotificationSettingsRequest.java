package com.EnglishApp.notification_service.domain.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record NotificationSettingsRequest(
        @NotNull Boolean enabled,
        @NotNull Boolean reviewReminderEnabled,
        @NotNull LocalTime reviewReminderTime,
        @NotNull Boolean streakReminderEnabled,
        @NotNull LocalTime streakReminderTime,
        @NotNull Boolean questEnabled,
        @NotNull Boolean achievementEnabled,
        @NotNull Boolean groupActivityEnabled,
        @NotNull Boolean socialEnabled,
        @NotNull Boolean systemEnabled
) {
}
