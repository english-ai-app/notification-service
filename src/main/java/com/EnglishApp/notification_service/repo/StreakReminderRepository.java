package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.domain.dto.StreakReminderCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class StreakReminderRepository {
    private final JdbcTemplate jdbcTemplate;

    public List<StreakReminderCandidate> findCandidates() {
        return jdbcTemplate.query("""
                SELECT s.id, s.user_id, s.reminder_time, u.timezone
                FROM notification_schedules s
                JOIN user_notification_settings u ON u.user_id = s.user_id
                JOIN notification_types t ON t.code = s.notification_type
                LEFT JOIN notification_preferences p
                  ON p.user_id = s.user_id AND p.channel = ? AND p.category = s.notification_type
                WHERE s.notification_type = ? AND s.is_enabled = TRUE
                  AND u.push_enabled = TRUE AND t.status = ?
                  AND COALESCE(p.is_enabled, t.default_enabled) = TRUE
                  AND EXISTS (SELECT 1 FROM device_tokens d WHERE d.user_id = s.user_id AND d.status = ?)
                ORDER BY s.user_id, s.reminder_time
                """, (rs, row) -> new StreakReminderCandidate(
                rs.getLong("id"), rs.getLong("user_id"),
                rs.getObject("reminder_time", LocalTime.class), rs.getString("timezone")),
                Const.PUSH_CHANNEL, Const.STREAK, Const.ACTIVE_STATUS, Const.ACTIVE_STATUS);
    }

    public boolean hasStudiedOnDate(Long userId, LocalDate activityDate, LocalDateTime start, LocalDateTime end) {
        Boolean completed = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM gamification_service.user_streak_days
                    WHERE user_id = ? AND activity_date = ?
                ) OR EXISTS (
                    SELECT 1 FROM gamification_service.user_progress
                    WHERE user_id = ? AND last_active_date = ? AND current_streak > 0
                ) OR EXISTS (
                    SELECT 1 FROM learning_service.practice_sessions
                    WHERE user_id = ? AND status = ? AND completed_at >= ? AND completed_at < ?
                )
                """, Boolean.class, userId, activityDate, userId, activityDate,
                userId, Const.COMPLETED_PRACTICE_STATUS, start, end);
        return Boolean.TRUE.equals(completed);
    }
}
