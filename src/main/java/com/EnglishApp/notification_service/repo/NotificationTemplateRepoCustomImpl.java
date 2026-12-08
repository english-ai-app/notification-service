package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public class NotificationTemplateRepoCustomImpl implements NotificationTemplateRepoCustom {
    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Optional<String> findTemplate(String notificationType, String timeCode) {
        List<?> rows = em.createNativeQuery("""
                SELECT v.value
                FROM option_set s
                JOIN option_set_value v ON v.option_set_id = s.id
                WHERE s.code = :code AND s.status = :activeStatus AND v.status = :activeStatus
                  AND v.code REGEXP '^([01][0-9]|2[0-3])[0-5][0-9]$'
                ORDER BY (v.code <= :timeCode) DESC, v.code DESC
                LIMIT 1
                """, String.class)
                .setParameter("code", Const.NOTIFICATION_TEMPLATE_PREFIX + notificationType)
                .setParameter("activeStatus", Const.OPTION_ACTIVE_STATUS)
                .setParameter("timeCode", timeCode)
                .getResultList();
        return rows.stream().map(String.class::cast).findFirst();
    }
}
