package com.EnglishApp.notification_service.repo;

import java.time.LocalDate;
import java.time.LocalTime;

public interface NotificationDeliveryRepoCustom {
    boolean claim(Long userId, String notificationType, LocalDate date, LocalTime time, String owner);

    void finish(String owner, String status, Long notificationId);
}
