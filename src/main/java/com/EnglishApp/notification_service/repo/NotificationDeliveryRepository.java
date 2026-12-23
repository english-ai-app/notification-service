package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationDelivery;
import com.EnglishApp.notification_service.domain.model.NotificationDeliveryId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, NotificationDeliveryId>, NotificationDeliveryRepoCustom {

    Optional<NotificationDelivery> findByOwnerAndStatus(String owner, String status);

    @Transactional
    default void finish(String owner, String status, Long notificationId) {
        Optional<NotificationDelivery> deliveryResult = findByOwnerAndStatus(owner, "PROCESSING");
        if (deliveryResult.isEmpty()) {
            return;
        }

        NotificationDelivery delivery = deliveryResult.get();
        delivery.setStatus(status);
        delivery.setNotificationId(notificationId);
        save(delivery);
    }
}
