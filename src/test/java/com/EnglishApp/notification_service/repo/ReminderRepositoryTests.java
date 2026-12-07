package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ReminderRepositoryTests {
    private DriverManagerDataSource source;
    private JdbcTemplate jdbc;
    private StreakReminderRepository repository;
    private final LocalDate date = LocalDate.of(2026, 12, 7);

    @BeforeEach
    void setUp() {
        source = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE SCHEMA gamification_service");
        jdbc.execute("CREATE SCHEMA learning_service");
        jdbc.execute("CREATE TABLE gamification_service.user_streak_days (user_id BIGINT, activity_date DATE)");
        jdbc.execute("CREATE TABLE gamification_service.user_progress (user_id BIGINT, last_active_date DATE, current_streak INT)");
        jdbc.execute("CREATE TABLE learning_service.practice_sessions (user_id BIGINT, status INT, completed_at DATETIME)");
        repository = new StreakReminderRepository(jdbc);
    }

    @Test
    void skipsRecordedStreakAndCompletedPracticeWhileGamificationIsDelayed() {
        jdbc.update("INSERT INTO gamification_service.user_streak_days VALUES (?, ?)", 1L, date);
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)",
                2L, Const.COMPLETED_PRACTICE_STATUS, date.atTime(7, 0));
        jdbc.update("INSERT INTO gamification_service.user_progress VALUES (?, ?, ?)", 4L, date, 5);

        assertTrue(repository.hasStudiedOnDate(1L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertTrue(repository.hasStudiedOnDate(2L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertTrue(repository.hasStudiedOnDate(4L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertFalse(repository.hasStudiedOnDate(3L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
    }

    @Test
    void unfinishedAndPreviousDaySessionsDoNotSuppressTodaysReminder() {
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)", 1L, 1, date.atTime(7, 0));
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)",
                1L, Const.COMPLETED_PRACTICE_STATUS, date.minusDays(1).atTime(23, 0));
        assertFalse(repository.hasStudiedOnDate(1L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
    }

    @Test
    void migratesStreakHistoryAndAllowsAnotherTypeAtTheSameTime() {
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__create_streak_reminder_deliveries.sql"))
                .execute(source);
        jdbc.update("""
                INSERT INTO streak_reminder_deliveries
                    (user_id, reminder_date, reminder_time, status, owner, attempts, claimed_at, notification_id)
                VALUES (?, ?, ?, 'SENT', 'previous-release', 1, CURRENT_TIMESTAMP, 100)
                """, 1L, date, LocalTime.NOON);
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V2__create_notification_deliveries.sql"))
                .execute(source);

        assertEquals(100L, jdbc.queryForObject("""
                SELECT notification_id FROM notification_deliveries
                WHERE user_id = 1 AND notification_type = 'STREAK'
                """, Long.class));
        NotificationDeliveryRepository deliveries = new NotificationDeliveryRepository(jdbc);
        assertTrue(deliveries.claim(1L, "REVIEW_REMINDER", date, LocalTime.NOON, UUID.randomUUID().toString()));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM notification_deliveries", Integer.class));
    }
}
