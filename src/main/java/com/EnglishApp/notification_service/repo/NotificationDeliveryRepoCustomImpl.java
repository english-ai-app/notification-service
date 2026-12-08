package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.common.Const;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;

public class NotificationDeliveryRepoCustomImpl implements NotificationDeliveryRepoCustom {
    private final TransactionTemplate writeTransaction;

    @PersistenceContext
    private EntityManager em;

    public NotificationDeliveryRepoCustomImpl(PlatformTransactionManager transactionManager) {
        this.writeTransaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public boolean claim(Long userId, String notificationType, LocalDate date, LocalTime time, String owner) {
        // Release locks from INSERT IGNORE before attempting to reclaim an existing delivery.
        Integer inserted = writeTransaction.execute(transaction -> em.createNativeQuery("""
                INSERT IGNORE INTO notification_deliveries
                    (user_id, notification_type, reminder_date, reminder_time, status, owner, attempts, claimed_at)
                VALUES (:userId, :notificationType, :reminderDate, :reminderTime, 'PROCESSING', :owner, 1, CURRENT_TIMESTAMP)
                """)
                .setParameter("userId", userId)
                .setParameter("notificationType", notificationType)
                .setParameter("reminderDate", date)
                .setParameter("reminderTime", time)
                .setParameter("owner", owner)
                .executeUpdate());
        if (Integer.valueOf(1).equals(inserted)) return true;
        return Boolean.TRUE.equals(writeTransaction.execute(transaction -> em.createNativeQuery("""
                UPDATE notification_deliveries
                SET status = 'PROCESSING', owner = :owner, attempts = attempts + 1, claimed_at = CURRENT_TIMESTAMP
                WHERE user_id = :userId AND notification_type = :notificationType
                  AND reminder_date = :reminderDate AND reminder_time = :reminderTime
                  AND attempts < :maxAttempts
                  AND (status = 'FAILED' OR
                       (status = 'PROCESSING' AND claimed_at < CURRENT_TIMESTAMP - INTERVAL '15' MINUTE))
                """)
                .setParameter("owner", owner)
                .setParameter("userId", userId)
                .setParameter("notificationType", notificationType)
                .setParameter("reminderDate", date)
                .setParameter("reminderTime", time)
                .setParameter("maxAttempts", Const.REMINDER_MAX_ATTEMPTS)
                .executeUpdate() == 1));
    }

    @Override
    @Transactional
    public void finish(String owner, String status, Long notificationId) {
        em.createNativeQuery("""
                UPDATE notification_deliveries
                SET status = :status, notification_id = :notificationId, updated_at = CURRENT_TIMESTAMP
                WHERE owner = :owner AND status = 'PROCESSING'
                """)
                .setParameter("status", status)
                .setParameter("notificationId", notificationId)
                .setParameter("owner", owner)
                .executeUpdate();
    }
}
