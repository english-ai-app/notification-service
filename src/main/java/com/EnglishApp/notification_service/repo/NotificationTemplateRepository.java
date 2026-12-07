package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NotificationTemplateRepository {
    private final JdbcTemplate jdbcTemplate;

    public Optional<String> findTemplate(String notificationType, String timeCode) {
        return jdbcTemplate.query("""
                SELECT v.value
                FROM option_set s
                JOIN option_set_value v ON v.option_set_id = s.id
                WHERE s.code = ? AND s.status = ? AND v.status = ?
                  AND v.code REGEXP '^([01][0-9]|2[0-3])[0-5][0-9]$'
                ORDER BY (v.code <= ?) DESC, v.code DESC
                LIMIT 1
                """, (rs, row) -> rs.getString("value"),
                Const.NOTIFICATION_TEMPLATE_PREFIX + notificationType,
                Const.OPTION_ACTIVE_STATUS, Const.OPTION_ACTIVE_STATUS, timeCode).stream().findFirst();
    }
}
