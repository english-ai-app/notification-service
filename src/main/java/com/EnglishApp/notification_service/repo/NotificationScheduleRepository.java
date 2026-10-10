package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationScheduleRepository extends JpaRepository<NotificationSchedule, Long> {
    List<NotificationSchedule> findByUserId(Long userId);

    List<NotificationSchedule> findByUserIdAndNotificationTypeOrderByReminderTimeAsc(
            Long userId,
            String notificationType
    );

    long deleteByUserIdAndNotificationType(Long userId, String notificationType);

    List<NotificationSchedule> findByEnabledTrueOrderByReminderTimeAsc();
}
