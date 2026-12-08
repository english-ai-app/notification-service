package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;

public interface NotificationScheduleRepository
        extends JpaRepository<NotificationSchedule, Long>, NotificationScheduleRepoCustom {
    List<NotificationSchedule> findByUserId(Long userId);

    List<NotificationSchedule> findByUserIdAndNotificationTypeOrderByReminderTimeAsc(Long userId, String notificationType);

    @Modifying(flushAutomatically = true)
    @Query("""
            delete from NotificationSchedule schedule
            where schedule.userId = :userId
              and schedule.notificationType = :notificationType
              and schedule.reminderTime = :reminderTime
            """)
    int deleteByUserIdAndNotificationTypeAndReminderTime(
            @Param("userId") Long userId,
            @Param("notificationType") String notificationType,
            @Param("reminderTime") LocalTime reminderTime
    );

    List<NotificationSchedule> findByEnabledTrueOrderByReminderTimeAsc();
}
