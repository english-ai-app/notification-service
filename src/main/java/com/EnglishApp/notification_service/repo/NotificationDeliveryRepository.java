package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;

@Repository
@RequiredArgsConstructor
public class NotificationDeliveryRepository {
    private final JdbcTemplate jdbcTemplate;

    public boolean claim(Long userId, String notificationType, LocalDate date, LocalTime time, String owner) {
        int inserted = jdbcTemplate.update("""
                INSERT IGNORE INTO notification_deliveries
                    (user_id, notification_type, reminder_date, reminder_time, status, owner, attempts, claimed_at)
                VALUES (?, ?, ?, ?, 'PROCESSING', ?, 1, CURRENT_TIMESTAMP)
                """, userId, notificationType, date, time, owner);
        if (inserted == 1) {
            return true;
        }
        return jdbcTemplate.update("""
                UPDATE notification_deliveries
                SET status = 'PROCESSING', owner = ?, attempts = attempts + 1, claimed_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND notification_type = ? AND reminder_date = ? AND reminder_time = ?
                  AND attempts < ?
                  AND (status = 'FAILED' OR
                       (status = 'PROCESSING' AND claimed_at < CURRENT_TIMESTAMP - INTERVAL 15 MINUTE))
                """, owner, userId, notificationType, date, time, Const.REMINDER_MAX_ATTEMPTS) == 1;
    }

    public void finish(String owner, String status, Long notificationId) {
        jdbcTemplate.update("""
                UPDATE notification_deliveries
                SET status = ?, notification_id = ?, updated_at = CURRENT_TIMESTAMP
                WHERE owner = ? AND status = 'PROCESSING'
                """, status, notificationId, owner);
    }
}
