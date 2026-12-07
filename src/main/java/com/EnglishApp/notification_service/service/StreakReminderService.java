package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.domain.dto.NotificationJobResponse;

public interface StreakReminderService {
    NotificationJobResponse sendDueReminders();
}
