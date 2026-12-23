package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.service.NotificationTemplateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NotificationTemplateRepositoryTests {
    private JdbcTemplate jdbc;
    private NotificationTemplateService service;
    private AnnotationConfigApplicationContext repositories;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource source = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;NON_KEYWORDS=VALUE;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE option_set (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(64) UNIQUE, "
                + "name VARCHAR(128), description VARCHAR(512), status INT)");
        jdbc.execute("CREATE TABLE option_set_value (id BIGINT AUTO_INCREMENT PRIMARY KEY, option_set_id BIGINT, "
                + "code VARCHAR(64), value VARCHAR(255), data_type VARCHAR(16), label VARCHAR(128), "
                + "sort_order INT, status INT, UNIQUE(option_set_id, code))");
        jdbc.update("INSERT INTO option_set (code, name, description, status) VALUES (?, ?, ?, ?)",
                Const.NOTIFICATION_TEMPLATE_PREFIX + Const.STREAK, "Streak notifications", "Test templates", Const.OPTION_ACTIVE_STATUS);
        Long optionSetId = jdbc.queryForObject("SELECT id FROM option_set WHERE code = ?",
                Long.class, Const.NOTIFICATION_TEMPLATE_PREFIX + Const.STREAK);
        insertTemplate(optionSetId, "0000", "Night reminder", "Take a rest, then keep learning tomorrow.");
        insertTemplate(optionSetId, "0700", "Morning reminder", "Start your day with a little English.");
        insertTemplate(optionSetId, "1200", "Noon reminder", "Take a short English break today.");
        insertTemplate(optionSetId, "1900", "Evening reminder", "Keep your streak going with a short lesson.");
        repositories = NotificationRepositoryTestConfiguration.open(source);
        service = new NotificationTemplateService(repositories.getBean(NotificationTemplateRepository.class), new ObjectMapper());
    }

    private void insertTemplate(Long optionSetId, String code, String title, String body) {
        jdbc.update("INSERT INTO option_set_value (option_set_id, code, value, data_type, label, sort_order, status) "
                        + "VALUES (?, ?, ?, 'JSON', ?, ?, ?)",
                optionSetId, code, "{\"title\":\"" + title + "\",\"body\":\"" + body + "\"}",
                code, Integer.parseInt(code.substring(0, 2)), Const.OPTION_ACTIVE_STATUS);
    }

    @AfterEach
    void closeRepositories() {
        if (repositories != null) repositories.close();
    }

    @Test
    void selectsDifferentMessagesAtMorningNoonAndEveningBoundaries() {
        String morning = service.resolve(Const.STREAK, LocalTime.of(7, 0)).getBody();
        String noon = service.resolve(Const.STREAK, LocalTime.of(12, 0)).getBody();
        String evening = service.resolve(Const.STREAK, LocalTime.of(19, 0)).getBody();
        assertNotEquals(morning, noon);
        assertNotEquals(noon, evening);
        assertEquals(morning, service.resolve(Const.STREAK, LocalTime.of(11, 59)).getBody());
        assertEquals(noon, service.resolve(Const.STREAK, LocalTime.of(12, 30)).getBody());
    }

    @Test
    void readsEditedDatabaseMessageWithoutRestartAndSeparatesTypes() {
        jdbc.update("UPDATE option_set_value SET value = ? WHERE code = '1200'",
                "{\"title\":\"Buổi trưa mới\",\"body\":\"Nội dung đã đổi\"}");
        assertEquals("Buổi trưa mới", service.resolve(Const.STREAK, LocalTime.NOON).getTitle());
        assertThrows(IllegalStateException.class, () -> service.resolve("REVIEW_REMINDER", LocalTime.NOON));
    }

    @Test
    void skipsDisabledTemplatesAndWrapsToPreviousEveningBeforeFirstActiveSlot() {
        jdbc.update("UPDATE option_set_value SET status = 0 WHERE code IN ('0000', '1200')");
        assertEquals(service.resolve(Const.STREAK, LocalTime.of(7, 0)).getBody(),
                service.resolve(Const.STREAK, LocalTime.NOON).getBody());
        assertEquals(service.resolve(Const.STREAK, LocalTime.of(19, 0)).getBody(),
                service.resolve(Const.STREAK, LocalTime.of(1, 0)).getBody());
    }

    @Test
    void rejectsInvalidTemplateJsonAndDisabledOptionSet() {
        jdbc.update("UPDATE option_set_value SET value = 'invalid json' WHERE code = '1200'");
        assertThrows(IllegalStateException.class, () -> service.resolve(Const.STREAK, LocalTime.NOON));
        jdbc.update("UPDATE option_set SET status = 0");
        assertThrows(IllegalStateException.class, () -> service.resolve(Const.STREAK, LocalTime.NOON));
    }
}
