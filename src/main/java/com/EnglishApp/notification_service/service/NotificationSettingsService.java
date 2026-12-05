package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.domain.dto.NotificationSettingsRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsResponse;

import java.time.LocalTime;

public interface NotificationSettingsService {
    NotificationSettingsResponse getSettings(long userId);

    NotificationSettingsResponse updateSettings(long userId, NotificationSettingsRequest request);

    NotificationSettingsResponse deleteReminderTime(
            long userId, String typeCode, LocalTime reminderTime);

    void initializeUserSettings(long userId);
}
