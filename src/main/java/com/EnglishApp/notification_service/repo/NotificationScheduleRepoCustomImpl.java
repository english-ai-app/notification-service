package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.domain.dto.StreakReminderCandidate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Transactional(readOnly = true)
public class NotificationScheduleRepoCustomImpl implements NotificationScheduleRepoCustom {
    @PersistenceContext
    private EntityManager em;

    @Override
    public List<StreakReminderCandidate> findCandidates() {
        List<?> rows = em.createNativeQuery("""
                SELECT s.id, s.user_id, s.reminder_time, u.timezone
                FROM notification_schedules s
                JOIN user_notification_settings u ON u.user_id = s.user_id
                JOIN notification_types t ON t.code = s.notification_type
                LEFT JOIN notification_preferences p
                  ON p.user_id = s.user_id AND p.channel = :pushChannel AND p.category = s.notification_type
                WHERE s.notification_type = :notificationType AND s.is_enabled = TRUE
                  AND u.push_enabled = TRUE AND t.status = :activeStatus
                  AND COALESCE(p.is_enabled, t.default_enabled) = TRUE
                  AND EXISTS (SELECT 1 FROM device_tokens d WHERE d.user_id = s.user_id AND d.status = :activeStatus)
                ORDER BY s.user_id, s.reminder_time
                """)
                .setParameter("pushChannel", Const.PUSH_CHANNEL)
                .setParameter("notificationType", Const.STREAK)
                .setParameter("activeStatus", Const.ACTIVE_STATUS)
                .getResultList();

        List<StreakReminderCandidate> candidates = new ArrayList<>(rows.size());
        for (Object result : rows) {
            Object[] row = (Object[]) result;
            Number scheduleId = (Number) row[0];
            Number userId = (Number) row[1];
            String timezone = (String) row[3];
            candidates.add(new StreakReminderCandidate(
                    scheduleId.longValue(),
                    userId.longValue(),
                    reminderTime(row[2]),
                    timezone));
        }
        return candidates;
    }

    @Override
    public boolean hasStudiedOnDate(Long userId, LocalDate activityDate, LocalDateTime start, LocalDateTime end) {
        Object completed = em.createNativeQuery("""
                        SELECT EXISTS (
                            SELECT 1 FROM gamification_service.user_streak_days
                            WHERE user_id = :userId AND activity_date = :activityDate AND completed = TRUE
                        ) OR EXISTS (
                            SELECT 1 FROM gamification_service.user_progress
                            WHERE user_id = :userId AND last_active_date = :activityDate AND current_streak > 0
                              AND NOT EXISTS (
                                  SELECT 1 FROM gamification_service.user_streak_days
                                  WHERE user_id = :userId AND activity_date = :activityDate
                                    AND freeze_used = TRUE AND completed = FALSE
                              )
                        ) OR EXISTS (
                            SELECT 1 FROM learning_service.practice_sessions
                            WHERE user_id = :userId AND status = :completedStatus
                              AND completed_at >= :start AND completed_at < :end
                        )
                        """)
                .setParameter("userId", userId)
                .setParameter("activityDate", activityDate)
                .setParameter("completedStatus", Const.COMPLETED_PRACTICE_STATUS)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
        return Boolean.TRUE.equals(completed) || (completed instanceof Number number && number.intValue() != 0);
    }

    private LocalTime reminderTime(Object value) {
        if (value == null) return null;
        return value instanceof Time time ? time.toLocalTime() : (LocalTime) value;
    }
}
