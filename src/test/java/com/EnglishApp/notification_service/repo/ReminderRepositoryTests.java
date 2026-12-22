package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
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
    private NotificationScheduleRepository repository;
    private AnnotationConfigApplicationContext repositories;
    private final LocalDate date = LocalDate.of(2026, 12, 7);

    @BeforeEach
    void setUp() {
        source = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE SCHEMA gamification_service");
        jdbc.execute("CREATE SCHEMA learning_service");
        jdbc.execute("CREATE TABLE gamification_service.user_streak_days (user_id BIGINT, activity_date DATE, completed BOOLEAN DEFAULT TRUE, freeze_used BOOLEAN DEFAULT FALSE)");
        jdbc.execute("CREATE TABLE gamification_service.user_progress (user_id BIGINT, last_active_date DATE, current_streak INT)");
        jdbc.execute("CREATE TABLE learning_service.practice_sessions (user_id BIGINT, status INT, completed_at DATETIME)");
        repositories = NotificationRepositoryTestConfiguration.open(source);
        repository = repositories.getBean(NotificationScheduleRepository.class);
    }

    @AfterEach
    void closeRepositories() {
        if (repositories != null) repositories.close();
    }

    @Test
    void skipsRecordedStreakAndCompletedPracticeWhileGamificationIsDelayed() {
        jdbc.update("INSERT INTO gamification_service.user_streak_days (user_id, activity_date) VALUES (?, ?)", 1L, date);
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)",
                2L, Const.COMPLETED_PRACTICE_STATUS, date.atTime(7, 0));
        jdbc.update("INSERT INTO gamification_service.user_progress VALUES (?, ?, ?)", 4L, date, 5);

        assertTrue(repository.hasStudiedOnDate(1L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertTrue(repository.hasStudiedOnDate(2L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertTrue(repository.hasStudiedOnDate(4L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
        assertFalse(repository.hasStudiedOnDate(3L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
    }

    @Test
    void freezeWithoutStudyDoesNotSuppressReminderAndLateStudyStillDoes() {
        jdbc.update("INSERT INTO gamification_service.user_streak_days VALUES (?, ?, FALSE, TRUE)", 5L, date);
        jdbc.update("INSERT INTO gamification_service.user_progress VALUES (?, ?, ?)", 5L, date, 5);
        assertFalse(repository.hasStudiedOnDate(5L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));

        jdbc.update("UPDATE gamification_service.user_streak_days SET completed = TRUE WHERE user_id = ?", 5L);
        assertTrue(repository.hasStudiedOnDate(5L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
    }

    @Test
    void unfinishedAndPreviousDaySessionsDoNotSuppressTodaysReminder() {
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)", 1L, 1, date.atTime(7, 0));
        jdbc.update("INSERT INTO learning_service.practice_sessions VALUES (?, ?, ?)",
                1L, Const.COMPLETED_PRACTICE_STATUS, date.minusDays(1).atTime(23, 0));
        assertFalse(repository.hasStudiedOnDate(1L, date, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
    }

    @Test
    void mapsReminderCandidateAndItsConfiguredTime() {
        jdbc.execute("CREATE TABLE notification_schedules (id BIGINT, user_id BIGINT, reminder_time TIME, notification_type VARCHAR(32), is_enabled BOOLEAN)");
        jdbc.execute("CREATE TABLE user_notification_settings (user_id BIGINT, timezone VARCHAR(64), push_enabled BOOLEAN)");
        jdbc.execute("CREATE TABLE notification_types (code VARCHAR(32), status INT, default_enabled BOOLEAN)");
        jdbc.execute("CREATE TABLE notification_preferences (user_id BIGINT, channel VARCHAR(32), category VARCHAR(32), is_enabled BOOLEAN)");
        jdbc.execute("CREATE TABLE device_tokens (user_id BIGINT, status INT)");
        jdbc.update("INSERT INTO notification_schedules VALUES (9, 7, ?, ?, TRUE)", LocalTime.NOON, Const.STREAK);
        jdbc.update("INSERT INTO user_notification_settings VALUES (7, 'Asia/Ho_Chi_Minh', TRUE)");
        jdbc.update("INSERT INTO notification_types VALUES (?, ?, TRUE)", Const.STREAK, Const.ACTIVE_STATUS);
        jdbc.update("INSERT INTO device_tokens VALUES (7, ?)", Const.ACTIVE_STATUS);

        var candidates = repository.findCandidates();
        assertEquals(1, candidates.size());
        assertEquals(9L, candidates.getFirst().getScheduleId());
        assertEquals(LocalTime.NOON, candidates.getFirst().getReminderTime());
        assertEquals("Asia/Ho_Chi_Minh", candidates.getFirst().getTimezone());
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
        NotificationDeliveryRepository deliveries = repositories.getBean(NotificationDeliveryRepository.class);
        String owner = UUID.randomUUID().toString();
        String nextOwner = UUID.randomUUID().toString();
        assertTrue(deliveries.claim(1L, "REVIEW_REMINDER", date, LocalTime.NOON, owner));
        assertFalse(deliveries.claim(1L, "REVIEW_REMINDER", date, LocalTime.NOON, nextOwner));
        deliveries.finish(owner, "FAILED", null);
        assertTrue(deliveries.claim(1L, "REVIEW_REMINDER", date, LocalTime.NOON, nextOwner));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM notification_deliveries", Integer.class));
    }
}
